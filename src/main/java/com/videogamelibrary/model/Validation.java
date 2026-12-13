package com.videogamelibrary.model;

import java.math.BigDecimal;
import java.util.regex.Pattern;

public final class Validation {
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$");

    private Validation() {
    }

    public static String required(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters.");
        }
        return trimmed;
    }

    public static int releaseYear(int year) {
        if (year < 1950 || year > 2100) {
            throw new IllegalArgumentException("Release year must be between 1950 and 2100.");
        }
        return year;
    }

    public static BigDecimal rating(BigDecimal rating) {
        if (rating != null && (rating.compareTo(BigDecimal.ZERO) < 0
                || rating.compareTo(BigDecimal.TEN) > 0
                || rating.stripTrailingZeros().scale() > 1)) {
            throw new IllegalArgumentException("Rating must be between 0 and 10, with at most one decimal place.");
        }
        return rating;
    }

    public static String email(String email) {
        String value = required(email, "Email", 254);
        if (!EMAIL_PATTERN.matcher(value).matches()) {
            throw new IllegalArgumentException("Enter a valid email address.");
        }
        return value;
    }
}
