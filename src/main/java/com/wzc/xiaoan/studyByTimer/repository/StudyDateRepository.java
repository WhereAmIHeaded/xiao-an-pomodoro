package com.wzc.xiaoan.studyByTimer.repository;
import com.wzc.xiaoan.entity.StudyDate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
public interface StudyDateRepository extends JpaRepository<StudyDate, Long> {
    @Modifying(flushAutomatically = true)
    @Query("delete from StudyDate d where d.id = :id and not exists (select s.id from StudySession s where s.studyDate.id = d.id)")
    void deleteIfEmpty(@Param("id") Long id);
    Optional<StudyDate> findByUserIdAndLocalDate(Long userId, LocalDate date);
}
