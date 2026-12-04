package com.wzc.xiaoan.dto;

import com.wzc.xiaoan.dto.SaveSessionDto.TaskTime;
import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.wzc.xiaoan.enums.StudyStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/** Null preserves a value; an empty task list explicitly removes all associations. */
public record UpdateSessionRequestDto(LocalDate studyDate,
    @PositiveOrZero @Max(9007199254L) Long studyMillis,
    @Size(max=4000) String message, StudyStatus studyStatus,
    Boolean clearMessage, Boolean clearStudyStatus,
    @Size(max=1000) List<@NotNull @Valid TaskTime> tasks) {
    @JsonAnySetter public void rejectUnknown(String name, Object value) { throw new IllegalArgumentException("Unknown session field"); }
}
