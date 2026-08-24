package com.foxconn.smtchangeover.enums;

import java.util.stream.Stream;

public enum FeederListDocumentExtension {
    XLS(".xls"),
    XLSX(".xlsx");

    private final String extension;

    FeederListDocumentExtension(String extension) {
        this.extension = extension;
    }

    public static boolean isValidExtension(String extension) {
        if (extension == null) {
            return false;
        }
        return Stream.of(FeederListDocumentExtension.values()).anyMatch(type -> type.extension.equalsIgnoreCase(extension));
    }
}