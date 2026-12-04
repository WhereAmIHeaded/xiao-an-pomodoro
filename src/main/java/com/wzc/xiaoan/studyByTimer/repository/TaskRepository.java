package com.wzc.xiaoan.studyByTimer.repository;
import com.wzc.xiaoan.entity.Task;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;
public interface TaskRepository extends JpaRepository<Task, Long> {
    List<Task> findByUserIdOrderByIdDesc(Long userId);
    Optional<Task> findByUserIdAndTaskName(Long userId, String name);
    Optional<Task> findByIdAndUserId(Long id, Long userId);
}
