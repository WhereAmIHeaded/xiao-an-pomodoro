package com.wzc.xiaoan.studyByTimer;

import com.wzc.xiaoan.dto.*;
import com.wzc.xiaoan.entity.*;
import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.studyByTimer.repository.*;
import com.wzc.xiaoan.studyByTimer.service.impl.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.*;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import jakarta.persistence.EntityManagerFactory;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

/** Runs ONLY against an explicitly supplied disposable schema. Hibernate creates/drops it. */
@EnabledIfEnvironmentVariable(named="TIMER_TEST_URL", matches="jdbc:mysql:.*timer_test.*")
class TimerDatabaseTest {
    @Configuration
    @EnableTransactionManagement
    @EnableJpaRepositories(basePackageClasses={StudySessionRepository.class,XiaoAnUserRepository.class})
    static class Config {
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory() {
            var f = new LocalContainerEntityManagerFactoryBean();
            f.setDataSource(new DriverManagerDataSource(System.getenv("TIMER_TEST_URL"),System.getenv("TIMER_TEST_USER"),System.getenv("TIMER_TEST_PASSWORD")));
            f.setPackagesToScan("com.wzc.xiaoan.entity"); f.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            f.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto","create-drop","hibernate.jdbc.time_zone","UTC")); return f;
        }
        @Bean PlatformTransactionManager transactionManager(EntityManagerFactory f) { return new JpaTransactionManager(f); }
        @Bean MutableClock clock() { return new MutableClock(); }
        @Bean StudyByTimerServiceImpl service(StudyDateRepository d,TaskRepository t,StudySessionRepository s,XiaoAnUserRepository u,MutableClock c) {
            return new StudyByTimerServiceImpl(d,t,s,u);
        }
    }
    static class MutableClock extends Clock {
        volatile Instant now=Instant.parse("2026-11-12T12:00:00Z");
        public Instant instant(){return now;} public ZoneId getZone(){return ZoneOffset.UTC;}
        public Clock withZone(ZoneId z){return this;}
    }
    static AnnotationConfigApplicationContext context;
    StudyByTimerServiceImpl service; XiaoAnUserRepository users; MutableClock clock;
    Long a,b;
    @BeforeAll static void open(){context=new AnnotationConfigApplicationContext(Config.class);}
    @AfterAll static void close(){context.close();}
    @BeforeEach void setup(){
        service=context.getBean(StudyByTimerServiceImpl.class); users=context.getBean(XiaoAnUserRepository.class); clock=context.getBean(MutableClock.class);
        clock.now=Instant.parse("2026-11-12T12:00:00Z"); a=user();b=user();
    }
    Long user(){var u=new XiaoAnUser();u.setEmail(UUID.randomUUID()+"@test.com");u.setName("Test");u.setPasswordHash("hash");u.setTotalStudyTime(0L);u.setCreatedAt(clock.now);u.setCreatedBy("test");return users.saveAndFlush(u).getId();}

    Long task(Long user) {
        var t=new Task(); t.setUser(users.findById(user).orElseThrow()); t.setTaskName(UUID.randomUUID().toString());
        return context.getBean(TaskRepository.class).saveAndFlush(t).getId();
    }
    SaveSessionDto draft(UUID id, long millis, Long task) {
        return new SaveSessionDto(id,LocalDate.of(2026,11,30),millis,"note",null,
            task==null?List.of():List.of(new SaveSessionDto.TaskTime(task,millis)));
    }
    @Test void reloadOwnershipEditingDeletionAndRetry() {
        var task=task(a); var id=UUID.randomUUID(); var request=draft(id,10_500,task);
        var saved=service.save(a,request);
        assertThat(saved.studyNanos()).isEqualTo(10_500_000_000L);
        assertThat(saved.studyDate()).isEqualTo(LocalDate.of(2026,11,30));
        assertThat(service.save(a,request)).isEqualTo(saved);
        assertThat(service.submission(a,id.toString())).isEqualTo(saved);
        assertThat(users.findById(a).orElseThrow().getTotalStudyTime()).isEqualTo(10);
        assertThatThrownBy(()->service.get(b,saved.id())).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(()->service.save(b,draft(UUID.randomUUID(),1000,task))).isInstanceOf(ResponseStatusException.class);
        var edit=new UpdateSessionRequestDto(LocalDate.of(2026,11,29),7000L,null,null,null,null,
            List.of(new SaveSessionDto.TaskTime(task,6000L)));
        var updated=service.updateSession(a,saved.id(),edit);
        assertThat(service.get(a,saved.id())).isEqualTo(updated);
        assertThat(updated.sessionTasks()).hasSize(1);
        assertThat(users.findById(a).orElseThrow().getTotalStudyTime()).isEqualTo(7);
        assertThatThrownBy(()->service.updateSession(a,saved.id(),new UpdateSessionRequestDto(null,1000L,null,null,null,null,null)))
            .isInstanceOf(ResponseStatusException.class);
        assertThat(service.get(a,saved.id()).studyNanos()).isEqualTo(7_000_000_000L);
        service.deleteSession(a,saved.id());
        assertThat(users.findById(a).orElseThrow().getTotalStudyTime()).isZero();
        assertThat(context.getBean(TaskRepository.class).findById(task)).isPresent();
    }
    @Test void failedSubmissionRollsBackAndConcurrentRetryCountsOnce() throws Exception {
        var task=task(a); var id=UUID.randomUUID();
        var bad=new SaveSessionDto(id,LocalDate.now(),1000L,null,null,List.of(new SaveSessionDto.TaskTime(task,2000L)));
        assertThatThrownBy(()->service.save(a,bad)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(()->service.submission(a,id.toString())).isInstanceOf(ResponseStatusException.class);
        var request=draft(id,9000,task); var pool=Executors.newFixedThreadPool(2);
        try {
            var go=new CountDownLatch(1);
            Callable<SessionResponse> save=()->{go.await();return service.save(a,request);};
            var x=pool.submit(save); var y=pool.submit(save); go.countDown();
            assertThat(x.get(20,TimeUnit.SECONDS)).isEqualTo(y.get(20,TimeUnit.SECONDS));
            assertThat(users.findById(a).orElseThrow().getTotalStudyTime()).isEqualTo(9);
        } finally {pool.shutdownNow();}
    }
}
