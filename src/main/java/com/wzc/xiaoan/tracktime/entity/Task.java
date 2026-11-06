package com.wzc.xiaoan.tracktime.entity;

import com.wzc.xiaoan.tracktime.enums.TaskStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks")
@Getter
@Setter
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(nullable = false)
    private String taskName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus taskStatus = TaskStatus.NEW;

    @OneToMany(mappedBy = "task")
    private List<SessionTask> sessionTasks = new ArrayList<>();

    private LocalDateTime completedDateTime;



    // Total minutes allocated to this task across its sessions.
//    @Transient
//    public long getTimeSpendOn() {
//        return sessionTasks.stream()
//                .mapToLong(SessionTask::getTimeSpent)
//                .sum();
//    }
}
