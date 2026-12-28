package com.demo.smartcampus.common.util;

import java.util.Locale;

/**
 * Utility for consistent email normalization across application layers and database queries.
 */
public final class EmailNormalizer {

    private EmailNormalizer() {
        // Prevent instantiation
    }

    /**
     * Normalizes an email address by trimming surrounding whitespace and converting to lower case.
     *
     * @param email raw email string
     * @return normalized email string or null if input was null
     */
    public static String normalize(String email) {
        if (email == null) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
