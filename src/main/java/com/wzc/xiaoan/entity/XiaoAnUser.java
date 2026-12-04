package com.wzc.xiaoan.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Getter
@Setter
@Entity
@Table(name = "users", uniqueConstraints =
        @UniqueConstraint(name = "uk_users_mobile_number", columnNames = "mobile_number"))
public class XiaoAnUser extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Size(max = 255)
    @NotNull
    @Column(name = "name", nullable = false)
    private String name;

    @Size(max = 255)
    @NotNull
    @Column(name = "email", nullable = false)
    private String email;

    @Size(max = 255)
    @NotNull
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Size(max = 30)
    @Column(name = "mobile_number", length = 30)
    private String mobileNumber;

    @NotNull
    @ColumnDefault("'0'")
    @Column(name = "total_study_time", nullable = false)
    private Long totalStudyTime;


}
