package com.wzc.xiaoan.studyByTimer.repository;
import com.wzc.xiaoan.entity.StudySession;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.time.LocalDate;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.Optional;
public interface StudySessionRepository extends JpaRepository<StudySession, Long> {
    @EntityGraph(attributePaths = {"studyDate", "sessionTasks", "sessionTasks.task"})
    List<StudySession> findByStudyDateUserIdOrderByIdDesc(Long userId);
    @EntityGraph(attributePaths = {"studyDate", "sessionTasks", "sessionTasks.task"})
    List<StudySession> findByStudyDateUserIdAndStudyDateLocalDateOrderByIdDesc(Long userId, LocalDate date);
    @EntityGraph(attributePaths = {"studyDate", "sessionTasks", "sessionTasks.task"})
    List<StudySession> findDistinctByStudyDateUserIdAndSessionTasksTaskIdOrderByIdDesc(Long userId, Long taskId);
    Optional<StudySession> findBySubmissionIdAndStudyDateUserId(String submissionId, Long userId);
    Optional<StudySession> findByIdAndStudyDateUserId(Long id, Long userId);
}
