package com.pdg.audit.model;

import lombok.Data;

@Data
public class AuditResult {
    private boolean isPass;
    private String riskLevel;
    private String detailAnalysis;
}
