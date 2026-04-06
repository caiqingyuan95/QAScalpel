package com.pdg.audit.model;

import lombok.Data;

@Data
public class TestCase {
    private String id;
    private String page;
    private String targetComponent;
    private String rule;
    private String fullDescription;
}
