package com.wzc.xiaoan.studyByTimer;

import com.wzc.xiaoan.auth.repository.XiaoAnUserRepository;
import com.wzc.xiaoan.dto.WorkspaceDtos.*;
import com.wzc.xiaoan.entity.*;
import com.wzc.xiaoan.enums.TaskStatus;
import com.wzc.xiaoan.studyByTimer.repository.*;
import com.wzc.xiaoan.studyByTimer.service.impl.*;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.List;
import java.util.Optional;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class WorkspaceServiceTest {
    final Instant now = Instant.parse("2026-11-14T12:00:00Z");
    final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    final TaskRepository tasks = mock(TaskRepository.class);
    final StudyDateRepository dates = mock(StudyDateRepository.class);
    final StudySessionRepository sessions = mock(StudySessionRepository.class);
    final XiaoAnUserRepository users = mock(XiaoAnUserRepository.class);
    final StudyByTimerServiceImpl timer = new StudyByTimerServiceImpl(dates, tasks, sessions, users);
    final WorkspaceService service = new WorkspaceService(tasks, sessions, users, timer, clock);
    StudySession session(long id, String date) {
        var user = new XiaoAnUser(); user.setId(1L);
        var day = new StudyDate(); day.setId(90L); day.setUser(user); day.setLocalDate(LocalDate.parse(date));
        var s = new StudySession(); s.setId(id); s.setStudyDate(day);
        s.setTotalStudyTime(Duration.ofSeconds(3000)); return s;
    }
    @Test void calendarCountsOnlyDaysWithSessionsAndStreakSurvivesUntilTomorrow() {
        when(sessions.findByStudyDateUserIdOrderByIdDesc(1L)).thenReturn(List.of(
            session(1,"2026-11-13"),session(2,"2026-11-13"),session(3,"2026-11-12"),session(4,"2026-11-09")));
        var result = service.calendar(1L,"UTC");
        assertThat(result.currentStreak()).isEqualTo(2); assertThat(result.longestStreak()).isEqualTo(2);
        assertThat(result.days()).hasSize(3);
        assertThat(result.days().getLast().sessionCount()).isEqualTo(2);
        assertThat(result.days().getLast().studyNanos()).isEqualTo(6_000_000_000_000L);
    }
    @Test void emptyCalendarHasNoStreakAndInvalidTimezoneIsRejected() {
        when(sessions.findByStudyDateUserIdOrderByIdDesc(1L)).thenReturn(List.of());
        assertThat(service.calendar(1L,"UTC").currentStreak()).isZero();
        assertThatThrownBy(()->service.calendar(1L,"bad/zone")).isInstanceOf(ResponseStatusException.class);
    }
    @Test void detailsCountRepeatedTaskSegmentsWithoutCountingOtherTasks() {
        var task = new Task(); task.setId(10L); task.setTaskName("Algorithms");
        when(tasks.findByIdAndUserId(10L,1L)).thenReturn(Optional.of(task));
        var s = session(1,"2026-11-13");
        for (int i=0;i<3;i++) {
            var segment = new SessionTask(); segment.setId((long)i); segment.setTask(i==1?new Task():task);
            if(i==1) { segment.getTask().setId(20L); }
            segment.setTotalStudyTime(Duration.ofSeconds(900)); s.addTask(segment);
        }
        when(sessions.findDistinctByStudyDateUserIdAndSessionTasksTaskIdOrderByIdDesc(1L,10L)).thenReturn(List.of(s));
        var result = service.details(1L,10L);
        assertThat(result.segmentCount()).isEqualTo(2); assertThat(result.sessionCount()).isEqualTo(1);
        assertThat(result.studyNanos()).isEqualTo(1_800_000_000_000L); assertThat(result.pauseNanos()).isZero();
        assertThat(result.days().getFirst().segmentCount()).isEqualTo(2);
    }
    @Test void tasksAreOwnedAndCreationTrimsNames() {
        var user = new XiaoAnUser(); user.setId(1L);
        when(users.lockById(1L)).thenReturn(Optional.of(user));
        when(tasks.saveAndFlush(any(Task.class))).thenAnswer(inv->inv.getArgument(0));
        assertThat(service.create(1L,new CreateTask("  Algorithms  ")).name()).isEqualTo("Algorithms");
        assertThatThrownBy(()->service.details(2L,10L)).isInstanceOf(ResponseStatusException.class);
        verify(sessions,never()).findDistinctByStudyDateUserIdAndSessionTasksTaskIdOrderByIdDesc(anyLong(),anyLong());
    }
    @Test void completionTimestampIsIdempotentAndClearedWhenReopened() {
        var user = new XiaoAnUser(); user.setId(1L); var task = new Task(); task.setId(10L);
        when(users.lockById(1L)).thenReturn(Optional.of(user)); when(tasks.findByIdAndUserId(10L,1L)).thenReturn(Optional.of(task));
        var done = service.status(1L,10L,new ChangeTaskStatus(TaskStatus.COMPLETED));
        assertThat(done.completedAt()).isEqualTo(LocalDateTime.ofInstant(now,ZoneOffset.UTC));
        assertThat(service.status(1L,10L,new ChangeTaskStatus(TaskStatus.COMPLETED)).completedAt()).isEqualTo(done.completedAt());
        assertThat(service.status(1L,10L,new ChangeTaskStatus(TaskStatus.NEW)).completedAt()).isNull();
    }
    @Test void deletingLastSessionChecksForAnEmptyStudyDayUnderUserLock() {
        var s = session(1,"2026-11-13"); var user = s.getStudyDate().getUser(); user.setTotalStudyTime(3000L);
        when(users.lockById(1L)).thenReturn(Optional.of(user)); when(sessions.findByIdAndStudyDateUserId(1L,1L)).thenReturn(Optional.of(s));
        timer.deleteSession(1L,1L);
        var order = inOrder(users,sessions,dates); order.verify(users).lockById(1L); order.verify(sessions).findByIdAndStudyDateUserId(1L,1L); order.verify(sessions).delete(s);
    }
    @Test void deletingTaskRemovesOnlyItsLinksAndPreservesSessionAndUserTotals() {
        var user = new XiaoAnUser(); user.setId(1L); user.setTotalStudyTime(3000L);
        var task = new Task(); task.setId(10L);
        var s = session(1,"2026-11-13");
        var other = new Task(); other.setId(20L);
        for (Task t : List.of(task,other)) {
            var link = new SessionTask(); link.setTask(t); link.setTotalStudyTime(Duration.ofSeconds(600)); s.addTask(link);
        }
        when(users.lockById(1L)).thenReturn(Optional.of(user));
        when(tasks.findByIdAndUserId(10L,1L)).thenReturn(Optional.of(task));
        service.delete(1L,10L);
        assertThat(s.getTotalStudyTime()).isEqualTo(Duration.ofSeconds(3000));
        assertThat(user.getTotalStudyTime()).isEqualTo(3000L);
        assertThat(s.getSessionTasks()).hasSize(1);
        assertThat(s.getSessionTasks().getFirst().getTask()).isSameAs(other);
        assertThat(task.getSessionTasks()).isEmpty();
        verify(tasks).delete(task); verify(sessions,never()).delete(any());
        assertThatThrownBy(() -> service.delete(1L,20L)).isInstanceOf(ResponseStatusException.class);
        verify(tasks,never()).delete(other);
    }
    @Test void renameChecksOwnershipAndRejectsDuplicateNames() {
        var user = new XiaoAnUser(); user.setId(1L);
        var task = new Task(); task.setId(10L); task.setTaskName("Old");
        when(users.lockById(1L)).thenReturn(Optional.of(user));
        when(tasks.findByIdAndUserId(10L,1L)).thenReturn(Optional.of(task));
        assertThat(service.rename(1L,10L,new CreateTask(" New ")).name()).isEqualTo("New");
        var other = new Task(); other.setId(20L);
        when(tasks.findByUserIdAndTaskName(1L,"Taken")).thenReturn(Optional.of(other));
        assertThatThrownBy(() -> service.rename(1L,10L,new CreateTask("Taken"))).isInstanceOf(ResponseStatusException.class);
        assertThat(task.getTaskName()).isEqualTo("New");
        assertThatThrownBy(() -> service.rename(1L,20L,new CreateTask("Other"))).isInstanceOf(ResponseStatusException.class);
    }

}
