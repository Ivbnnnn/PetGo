package ru.mirea.petgo.android.auth;

import java.nio.charset.StandardCharsets;

public final class AccountRules {
    private AccountRules() {}

    public static boolean validPassword(String value) {
        return !value.trim().isEmpty()
                && value.codePointCount(0, value.length()) >= 12
                && value.getBytes(StandardCharsets.UTF_8).length <= 72
                && value.indexOf(0) == -1;
    }
}
