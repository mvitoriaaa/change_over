package com.foxconn.smtchangeover.enums;

public enum Role {
    ADMIN,
    PRODUCT,
    USER,
    OPERATOR,
    TECHNICIAN,
    COORDINATOR,
    MANAGER;

    public String withPrefix() {
        return "ROLE_" + this.name();
    }
}