package com.foxconn.smtchangeover.security;

public class AuditContextHolder {
    private static final ThreadLocal<String> currentAuditor = new ThreadLocal<>();
    private static final ThreadLocal<String> currentRegister = new ThreadLocal<>();

    public static void setUserName(String userName, String register) {
        currentAuditor.set(userName);
        currentRegister.set(register);
    }

    public static String getUserName() {
        return currentAuditor.get();
    }

    public static String getRegister() {
        return currentRegister.get();
    }

    public static void clear() {
        currentAuditor.remove();
        currentRegister.remove();
    }
}