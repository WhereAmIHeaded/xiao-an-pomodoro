package com.wzc.xiaoan.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;

/** Accumulated time for one task within a completed session. */
@Entity
@Table(name = "session_tasks", uniqueConstraints = @UniqueConstraint(columnNames = {"study_session_id", "task_id"}))
@Getter
@Setter
public class SessionTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_session_id", nullable = false)
    private StudySession studySession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(nullable = false)
    private Duration totalStudyTime = Duration.ZERO;

}
