package com.wzc.xiaoan.dto;
import com.wzc.xiaoan.enums.StudyStatus;
import jakarta.validation.constraints.Size;
import com.fasterxml.jackson.annotation.JsonAnySetter;
/** Replacement of editable metadata: null clears; empty message remains empty. */
public record EditSessionRequestDto(@Size(max=4000) String message, StudyStatus studyStatus) {
    @JsonAnySetter
    public void rejectUnknownField(String name, Object value) {
        throw new IllegalArgumentException("Only message and studyStatus can be edited");
    }
}
