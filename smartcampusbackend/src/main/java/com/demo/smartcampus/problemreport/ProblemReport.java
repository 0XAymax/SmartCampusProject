package com.demo.smartcampus.problemreport;

import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "problem_reports")
public class ProblemReport {
    @Id @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id", nullable = false)
    private Classroom classroom;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id")
    private User reporter;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ProblemCategory category;
    @Column(nullable = false, length = 2000)
    private String description;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private ProblemStatus status = ProblemStatus.OPEN;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ProblemReport() { }

    public ProblemReport(Classroom classroom, User reporter, ProblemCategory category, String description) {
        this.classroom = classroom;
        this.reporter = reporter;
        this.category = category;
        this.description = description;
    }

    @PrePersist
    void createTimestamps() { createdAt = Instant.now(); updatedAt = createdAt; }
    @PreUpdate
    void updateTimestamp() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public Classroom getClassroom() { return classroom; }
    public User getReporter() { return reporter; }
    public ProblemCategory getCategory() { return category; }
    public String getDescription() { return description; }
    public ProblemStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setStatus(ProblemStatus status) { this.status = status; }
}
