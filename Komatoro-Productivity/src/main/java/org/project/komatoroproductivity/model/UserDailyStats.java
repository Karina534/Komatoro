package org.project.komatoroproductivity.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.time.LocalDate;

@Getter
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
@Table(name = "user_daily_stats",
        uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "date"}))
public class UserDailyStats extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ToString.Include
    @Column(name = "date", nullable = false, updatable = false)
    private LocalDate date = LocalDate.now();

    @ToString.Include
    @Min(0)
    @Column(name = "focus_minutes", nullable = false)
    private Integer focusMinutes = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "pomodoro_count", nullable = false)
    private Integer pomodoroCount = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "interruptions_count", nullable = false)
    private Integer interruptionsCount = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "pause_count", nullable = false)
    private Integer pauseCount = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "pause_minutes", nullable = false)
    private Integer pauseMinutes = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "rest_time", nullable = false)
    private Integer restTime = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    public UserDailyStats() {
    }

    public UserDailyStats(User user) {
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }
}
