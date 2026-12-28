package com.meetspace.security;

import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {
    private PasswordPolicy() {}

    public static boolean canHash(String password) {
        return password != null && !password.isBlank()
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    public static boolean validNewPassword(String password) {
        return canHash(password) && password.codePointCount(0, password.length()) >= 12;
    }
}
