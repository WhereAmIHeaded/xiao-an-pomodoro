package com.wzc.xiaoan.tracktime.entity;

import com.wzc.xiaoan.tracktime.enums.StudyStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "study_sessions")
@Getter
@Setter
public class StudySession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_date_id", nullable = false)
    private StudyDate studyDate;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private StudyStatus myStatus;

    @OneToMany(mappedBy = "studySession")
    private List<SessionTask> sessionTasks = new ArrayList<>();

    @NotNull
    @Column(nullable = false)
    private LocalDateTime startTime;

    // Null while the session is running.
    private LocalDateTime finishedTime;

//    public void setStartTime(LocalDateTime startTime) {
//        this.startTime = startTime == null ? null : startTime.truncatedTo(ChronoUnit.MINUTES);
//    }
//
//    public void setFinishedTime(LocalDateTime finishedTime) {
//        this.finishedTime = finishedTime == null ? null : finishedTime.truncatedTo(ChronoUnit.MINUTES);
//    }
//
//    // Calculated in minutes; null until the session has finished.
//    @Transient
//    public Long getDuration() {
//        if (startTime == null || finishedTime == null) {
//            return null;
//        }
//        return Duration.between(startTime, finishedTime).toMinutes();
//    }
//
//    @Transient
//    @AssertTrue(message = "Finished time must not be before start time")
//    public boolean isTimeRangeValid() {
//        return startTime == null || finishedTime == null || !finishedTime.isBefore(startTime);
//    }
}
