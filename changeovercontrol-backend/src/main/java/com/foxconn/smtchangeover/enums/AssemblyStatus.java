package com.foxconn.smtchangeover.enums;

public enum AssemblyStatus {
    NO_STARTED("Não Iniciada"),
    IN_PROGRESS("Em Progresso"),
    PAUSED("Pausada"),
    COMPLETED("Concluída"),
    CANCELLED("Cancelada");

    private final String displayName;

    AssemblyStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}