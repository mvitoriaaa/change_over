package com.foxconn.smtchangeover.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum BomDocumentExtension {
    XLS(".xls"),
    XLSX(".xlsx");

    private final String extension;

    public static boolean isValidExtension(String extension) {
        for (BomDocumentExtension docExt : values()) {
            if (docExt.extension.equalsIgnoreCase(extension)) {
                return true;
            }
        }
        return false;
    }
}