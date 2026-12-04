package com.wzc.xiaoan.entity;

import com.wzc.xiaoan.enums.StudyStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "study_sessions")
@Getter
@Setter
public class StudySession {
    /** Completed personal study record with editable accumulated duration. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(length = 36, unique = true)
    private String submissionId;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "study_date_id", nullable = false)
    private StudyDate studyDate;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private StudyStatus studyStatus;

    @OneToMany(mappedBy = "studySession", cascade = CascadeType.ALL, orphanRemoval = true)
    @Setter(AccessLevel.NONE)
    private List<SessionTask> sessionTasks = new ArrayList<>();

    @Column
    private Duration totalStudyTime = Duration.ZERO;

    /** Maintains both sides of the task association. */
    public void addTask(SessionTask link) {
        link.setStudySession(this);
        sessionTasks.add(link);
        link.getTask().getSessionTasks().add(link);
    }

    /** Removes only this task association, preserving the reusable task. */
    public void removeTask(SessionTask link) {
        sessionTasks.remove(link);
        link.getTask().getSessionTasks().remove(link);
    }
}
