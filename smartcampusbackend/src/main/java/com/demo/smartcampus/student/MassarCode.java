package com.demo.smartcampus.student;

import java.util.Locale;

/** National student code: one letter followed by nine digits. */
public final class MassarCode {
    public static final String PATTERN = "[A-Za-z][0-9]{9}";

    private MassarCode() {
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().toUpperCase(Locale.ROOT);
    }

    public static boolean isValid(String value) {
        return value != null && value.matches(PATTERN);
    }
}
