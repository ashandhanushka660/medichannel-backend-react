package com.medichannel.service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Canonical hospital room identifier.
 *
 * <p>Existing data uses identifiers such as {@code R01} and {@code R001};
 * both are retained while arbitrary long values are rejected.</p>
 */
public final class RoomNumber {

    private static final Pattern FORMAT = Pattern.compile("^R\\d{2,3}$");

    private RoomNumber() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Room number is required.");
        }

        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!FORMAT.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "Room numbers use the format R01 or R001."
            );
        }
        return normalized;
    }

    public static boolean isValid(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return FORMAT.matcher(value.trim().toUpperCase(Locale.ROOT)).matches();
    }
}
