package com.wzc.xiaoan.entity;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.Duration;
@Converter(autoApply = true)
public class DurationNanosConverter implements AttributeConverter<Duration, Long> {
    public Long convertToDatabaseColumn(Duration value) { return value == null ? null : value.toNanos(); }
    public Duration convertToEntityAttribute(Long value) { return value == null ? null : Duration.ofNanos(value); }
}
