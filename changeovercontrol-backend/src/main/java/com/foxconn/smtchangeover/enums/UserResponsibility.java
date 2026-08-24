package com.foxconn.smtchangeover.enums;

import lombok.Getter;

@Getter
public enum UserResponsibility{
    APPROVE("Aprovação"),
    TECHNICIAN("Técnico"),
    COORDINATOR("Coordenador"),
    MANAGER("Gerente"),
    OBSERVER("Ciência");

    private final String description;

    UserResponsibility(String description) {
        this.description = description;
    }
}