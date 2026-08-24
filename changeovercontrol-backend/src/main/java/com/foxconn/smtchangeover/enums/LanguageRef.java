package com.foxconn.smtchangeover.enums;

public enum LanguageRef {
    EN("en"),
    PT_BR("pt-BR");

    private final String code;

    LanguageRef(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}