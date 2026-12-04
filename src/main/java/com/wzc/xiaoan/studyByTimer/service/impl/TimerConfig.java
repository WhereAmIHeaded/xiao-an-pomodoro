package com.wzc.xiaoan.studyByTimer.service.impl;
import org.springframework.context.annotation.*;
import java.time.Clock;
@Configuration
public class TimerConfig {
    @Bean public Clock studyClock() { return Clock.systemUTC(); }
}
