package com.foxconn.smtchangeover.enums;

import lombok.Getter;

@Getter
public enum UseToEnum {
    CHECKLIST("Checklist"),
    FAI("FAI"),
    CHANGE_OVER_REPORT("Relatório Change Over"),
    AUTO_SCALE("Escalada Automática");

    private final String description;

    UseToEnum(String description) {
        this.description = description;
    }

}