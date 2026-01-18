package com.planxcel.planxcel.enums;

/**
 * Enum representing the roles available in the application.
 * LEAD: Project lead who can create, update, and delete sprints and tasks
 * EMPLOYEE: Regular employee who can view sprints and update assigned tasks
 */
public enum Role {
    LEAD("ROLE_LEAD"),
    EMPLOYEE("ROLE_EMPLOYEE");

    private final String authority;

    Role(String authority) {
        this.authority = authority;
    }

    public String getAuthority() {
        return authority;
    }
}

