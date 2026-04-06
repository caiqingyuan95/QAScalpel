package com.pdg.audit.model;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "audit_task")
public class AuditTask {

    @Id
    private String id;

    private String excelPath;

    private String vueProjectPath;

    private String status; // PENDING, RUNNING, COMPLETED, FAILED

    private int totalCases;

    private int processedCases;

    private String currentCase;

    private String passRate;

    private LocalDateTime createdAt;

    private LocalDateTime completedAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
