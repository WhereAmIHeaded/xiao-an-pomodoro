package com.wzc.xiaoan.tracktime.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "session_tasks", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"study_session_id", "task_id"})
})
@Getter
@Setter
public class SessionTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "study_session_id", nullable = false)
    private StudySession studySession;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    // Minutes spent on this task during this session.
    @PositiveOrZero
    @Column(nullable = false)
    private long timeSpent;
}
