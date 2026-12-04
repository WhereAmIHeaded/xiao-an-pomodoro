package com.wzc.xiaoan.dto;

import com.wzc.xiaoan.enums.StudyStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Final local draft submission. Durations are whole milliseconds, safe in JavaScript. */
public record SaveSessionDto(@NotNull UUID submissionId, @NotNull LocalDate studyDate,
    @NotNull @PositiveOrZero @Max(9007199254L) Long studyMillis,
    @Size(max=4000) String message, StudyStatus studyStatus,
    @NotNull @Size(max=1000) List<@NotNull @Valid TaskTime> tasks) {
    public record TaskTime(@NotNull @Positive Long taskId,
        @NotNull @PositiveOrZero @Max(9007199254L) Long studyMillis) {}
}
