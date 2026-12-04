package com.wzc.xiaoan.studyByTimer;

import com.wzc.xiaoan.dto.*;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class SessionEditingTest {
    @Test void validatesDurationLimitsAndNestedTasks() {
        try(var f=Validation.buildDefaultValidatorFactory()) {
            var v=f.getValidator();
            assertThat(v.validate(new SaveSessionDto(UUID.randomUUID(),LocalDate.now(),0L,null,null,List.of()))).isEmpty();
            assertThat(v.validate(new SaveSessionDto(UUID.randomUUID(),LocalDate.now(),-1L,null,null,List.of()))).isNotEmpty();
            assertThat(v.validate(new SaveSessionDto(UUID.randomUUID(),LocalDate.now(),1000L,null,null,List.of(new SaveSessionDto.TaskTime(0L,-1L))))).isNotEmpty();
            assertThat(v.validate(new UpdateSessionRequestDto(null,9007199255L,null,null,null,null,null))).isNotEmpty();
        }
    }
}
