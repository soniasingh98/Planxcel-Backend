package com.planxcel.planxcel.enums;

/**
 * Enum representing task statuses in a workflow.
 * Tasks progress through these states during the development lifecycle.
 */
public enum TaskStatus {
    READY_TO_START("Ready to Start"),
    IN_DEV("In Development"),
    IN_REVIEW("In Review"),
    IN_QA("In QA"),
    IN_UAT("In UAT"),
    DONE("Done");

    private final String displayName;

    TaskStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

