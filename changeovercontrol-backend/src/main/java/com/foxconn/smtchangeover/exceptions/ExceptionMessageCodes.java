package com.foxconn.smtchangeover.exceptions;

import java.util.Map;

public final class ExceptionMessageCodes {
    public static final String DEFAULT_CODE = "error.generic.unexpected";

    private static final Map<Class<? extends Throwable>, String> CODES = Map.ofEntries(
            Map.entry(WoNumberAlreadyExistsException.class, "error.create.work-order.work-order-number.already-exist"),
            Map.entry(WoSapNumberAlreadyExistsException.class, "error.create.work-order.sap-number.already-exist")
    );

    private ExceptionMessageCodes() {
    }

    public static String resolve(Class<? extends Throwable> exceptionClass) {
        return CODES.getOrDefault(exceptionClass, DEFAULT_CODE);
    }
}