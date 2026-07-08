package org.project.komatoroproductivity.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

@Getter
@Setter
@ToString(callSuper = true, onlyExplicitlyIncluded = true)
@Entity
@Table(name = "tomato_sessions")
public class TomatoSession extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id")
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "folder_id")
    private Folder folder;

    @Column(name = "folder_id_copy")
    private Long folderIdCopy;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private TomatoType type = TomatoType.TIMER;

    @ToString.Include
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private TomatoStatus status = TomatoStatus.RUNNING;

    @ToString.Include
    @Column(name = "start_time", nullable = false)
    private Instant startTime;

    @Column(name = "end_time")
    private Instant endTime;

    @ToString.Include
    @Min(1)
    @Max(480)
    @Column(name = "intended_minutes", nullable = false)
    private Integer intendedMinutes = 25;

    @ToString.Include
    @Min(0)
    @Column(name = "total_minutes", nullable = false)
    private Integer totalActiveMinutes = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "pause_count", nullable = false)
    private Integer pauseCount = 0;

    @ToString.Include
    @Min(0)
    @Column(name = "pause_minutes", nullable = false)
    private Integer pauseMinutes = 0;

    @Column(name = "last_resume_time")
    private Instant lastResumeTime;

    @ToString.Include
    @Column(name = "created_at")
    private Instant createdAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long version = 0L;

    public TomatoSession() {
    }

    public TomatoSession(User user, Task task, TomatoType type, Integer intendedMinutes) {
        this.user = user;
        this.task = task;
        this.type = type;
        this.intendedMinutes = intendedMinutes;
    }

    public TomatoSession(User user, Integer intendedMinutes) {
        this.user = user;
        this.intendedMinutes = intendedMinutes;
    }

    public TomatoSession(User user) {
        this.user = user;
    }

    @Deprecated
    public Integer getTotalMinutes() {
        return totalActiveMinutes;
    }

    @Deprecated
    public void setTotalMinutes(Integer totalMinutes) {
        this.totalActiveMinutes = totalMinutes;
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = Instant.now();
        }
        if (this.startTime == null) {
            this.startTime = Instant.now();
        }
        if (this.lastResumeTime == null && this.status == TomatoStatus.RUNNING) {
            this.lastResumeTime = this.startTime;
        }
        if (this.type == null) {
            this.type = TomatoType.TIMER;
        }
        if (this.status == null) {
            this.status = TomatoStatus.RUNNING;
        }
    }

    @PreUpdate
    protected void validateTimestamps() {
        if (this.endTime != null && this.endTime.isBefore(this.startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
        if (this.lastResumeTime != null && this.lastResumeTime.isBefore(this.startTime)) {
            throw new IllegalArgumentException("Last resume time must be after start time");
        }
    }
}
