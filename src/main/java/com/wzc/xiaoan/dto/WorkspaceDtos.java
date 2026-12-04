package com.wzc.xiaoan.dto;

import com.wzc.xiaoan.enums.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class WorkspaceDtos {
    private WorkspaceDtos() {}
    public record CreateTask(@NotBlank @Size(max = 255) String name) {}
    public record ChangeTaskStatus(@NotNull TaskStatus status) {}
    public record TaskInfo(Long id, String name, TaskStatus status, LocalDateTime completedAt, long studyNanos) {}
    public record DayInfo(LocalDate date, int sessionCount, long studyNanos) {}
    public record CalendarInfo(List<DayInfo> days, int currentStreak, int longestStreak) {}
    public record TaskDay(LocalDate date, int sessionCount, int segmentCount, long studyNanos, long pauseNanos) {}
    public record TaskDetails(TaskInfo task, int sessionCount, int segmentCount, int studyDayCount,
                              long studyNanos, long pauseNanos, Instant firstStudiedAt, Instant lastStudiedAt,
                              List<TaskDay> days, List<SessionResponse> sessions) {}
}
