package com.wzc.xiaoan.tracktime.entity;

import com.wzc.xiaoan.tracktime.enums.DailyRating;
import com.wzc.xiaoan.tracktime.enums.StudyStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "study_dates")
@Getter
@Setter
public class StudyDate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false)
    private Long id;

    @NotNull
    @Column(nullable = false, unique = true)
    private LocalDate date;

    @OneToMany(mappedBy = "studyDate",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudySession> studySessions = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private DailyRating myRatingToday;

    @Column(columnDefinition = "TEXT")
    private String statusDescription;

    @Column(nullable = false)
    private boolean isBreakDay;

    @Column(columnDefinition = "TEXT")
    private String messageToMyself;
}
