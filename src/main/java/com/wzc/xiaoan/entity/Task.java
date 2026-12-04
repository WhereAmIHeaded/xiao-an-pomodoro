package com.wzc.xiaoan.entity;

import com.wzc.xiaoan.enums.TaskStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tasks", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "task_name"}))
@Getter
@Setter
public class Task {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private XiaoAnUser user;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 255)
    @Column(name = "task_name", nullable = false, columnDefinition = "varchar(255) COLLATE utf8mb4_bin")
    private String taskName;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus taskStatus = TaskStatus.NEW;

    @OneToMany(mappedBy = "task")
    @Setter(AccessLevel.NONE)
    private List<SessionTask> sessionTasks = new ArrayList<>();

    private LocalDateTime completedDateTime;

}
