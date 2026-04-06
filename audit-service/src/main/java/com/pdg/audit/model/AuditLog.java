package com.pdg.audit.model;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String taskId;

    private String testCaseId;

    @Column(length = 2000)
    private String testCaseDesc;

    private boolean pass;

    private String riskLevel;

    @Lob
    private String detailAnalysis;

    private String codeFile;

    @Lob
    private String templateSnippet;

    @Lob
    private String scriptSnippet;
}
