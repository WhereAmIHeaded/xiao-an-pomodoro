package com.wzc.xiaoan.dto;

import java.time.Instant;

/** Accumulated task duration in nanoseconds; legacy timestamp fields are null and pauseNanos zero. */
public record SessionTaskResponse(Long id, Long taskId, Instant startingTime,
                                  Instant finishingTime, long studyNanos, long pauseNanos) {}
