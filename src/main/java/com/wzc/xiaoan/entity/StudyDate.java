package com.wzc.xiaoan.entity;

import com.wzc.xiaoan.enums.DailyRating;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "study_dates", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "date"}))
@Getter
@Setter
public class StudyDate {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private XiaoAnUser user;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(nullable = false)
    private Long id;

    @NotNull
    @Column(name = "date", nullable = false)
    private LocalDate localDate;

    @OneToMany(mappedBy = "studyDate",cascade = CascadeType.ALL, orphanRemoval = true)
    private List<StudySession> studySessions = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    @Column(length = 16)
    private DailyRating myRatingToday;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(nullable = false)
    private boolean isBreakDay;

    @Column(columnDefinition = "TEXT")
    private String messageToMyself;

    /** Calendar date in the selected timezone, starting at midnight. */
    public static LocalDate dateAt(Instant instant, ZoneId zone) {
        return instant.atZone(zone).toLocalDate();
    }
}
