package com.wzc.xiaoan.dto;
import com.wzc.xiaoan.enums.StudyStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
/** Completed duration record. Timestamp fields are null and pauseNanos is zero for legacy clients.
 * taskId is only used by the frontend's local draft; persisted records have no active task.
 * studyNanos remains nanoseconds for existing calendar/statistics clients.
 */
public record SessionResponse(Long id, String lifecycle, LocalDate studyDate,
    Instant startingTime, Instant finishingTime, Instant pausedAt,
    long studyNanos, long pauseNanos, String message, StudyStatus studyStatus, Long taskId,
    List<SessionTaskResponse> sessionTasks) {
    /** Compatibility constructor for clients constructing the original snapshot. */
    public SessionResponse(Long id, String lifecycle, LocalDate studyDate,
        Instant startingTime, Instant finishingTime, Instant pausedAt,
        long studyNanos, long pauseNanos, String message, StudyStatus studyStatus, Long taskId) {
        this(id, lifecycle, studyDate, startingTime, finishingTime, pausedAt,
            studyNanos, pauseNanos, message, studyStatus, taskId, List.of());
    }
}
