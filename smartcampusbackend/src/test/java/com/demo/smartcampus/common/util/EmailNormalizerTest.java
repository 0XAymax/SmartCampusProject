package com.demo.smartcampus.common.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class EmailNormalizerTest {

    @Test
    void shouldNormalizeEmailByTrimmingAndLowercasing() {
        assertEquals("user@example.com", EmailNormalizer.normalize("  User@Example.COM  "));
        assertEquals("student@smartcampus.ma", EmailNormalizer.normalize("Student@SmartCampus.MA"));
    }

    @Test
    void shouldHandleNullEmailSafely() {
        assertNull(EmailNormalizer.normalize(null));
    }
}
