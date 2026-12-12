package com.medichannel.service;

import java.util.regex.Pattern;

/**
 * Canonical form for Sri Lanka Medical Council (SLMC) registration numbers.
 *
 * The hospital roster and the seed data use SLMC-#####. Legacy records may use
 * the eight-digit SLMC form as well. Staff may type the
 * number with a space, a lower-case prefix or no prefix at all, so the value
 * is normalised before it is validated and stored.
 */
public final class SlmcRegistrationNumber {

    private static final Pattern FORMAT =
            Pattern.compile("^SLMC-(?:\\d{5}|\\d{8})$");

    private SlmcRegistrationNumber() {
    }

    public static String normalize(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                    "Registration number is required."
            );
        }

        String digits = value.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            throw new IllegalArgumentException(
                    "SLMC registration numbers use the format SLMC-12345 or SLMC-01112555."
            );
        }

        String normalized = "SLMC-" + digits;
        if (!FORMAT.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                    "SLMC registration numbers use the format SLMC-12345 or SLMC-01112555."
            );
        }
        return normalized;
    }

    public static boolean isValid(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        String digits = value.replaceAll("[^0-9]", "");
        return FORMAT.matcher("SLMC-" + digits).matches();
    }
}
