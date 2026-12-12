package com.medichannel.config;

import java.net.URI;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

public final class FrontendOrigins {

    private static final List<String> REQUIRED_ORIGINS = List.of(
            "http://34.80.137.3:3000",
            "https://medichannel-f.vercel.app",
            "https://app.medichannel.dpdns.org",
            "https://medichannel-frontend-react.vercel.app",
            "https://medichannel-frontend-nxt-rct-4ybx-beta.vercel.app",
            "https://medichannel-frontend-nxt-rct-seven.vercel.app"
    );

    private FrontendOrigins() {
    }

    public static List<String> resolve(String configuredOrigins) {
        LinkedHashSet<String> origins = new LinkedHashSet<>();

        if (configuredOrigins != null) {
            if (Arrays.stream(configuredOrigins.split(","))
                    .map(String::trim)
                    .anyMatch("*"::equals)) {
                throw new IllegalStateException(
                        "APP_FRONTEND_ORIGIN must list explicit origins, not '*'."
                );
            }

            Arrays.stream(configuredOrigins.split(","))
                    .map(FrontendOrigins::normalise)
                    .filter(origin -> origin != null && !origin.isEmpty())
                    .forEach(origins::add);
        }

        REQUIRED_ORIGINS.stream()
                .map(FrontendOrigins::normalise)
                .forEach(origins::add);

        if (origins.isEmpty() || origins.contains("*")) {
            throw new IllegalStateException(
                    "APP_FRONTEND_ORIGIN must list explicit origins, not '*'."
            );
        }

        return List.copyOf(origins);
    }

    /**
     * Trims surrounding whitespace and any trailing slash, lower-cases the
     * scheme/host and drops values that are not a plain http(s) origin. The
     * browser never sends a trailing slash in the Origin header, so a config
     * value such as "https://app.example.com/" would otherwise never match.
     */
    private static String normalise(String rawOrigin) {
        if (rawOrigin == null) return null;

        String candidate = rawOrigin.trim();
        while (candidate.endsWith("/")) {
            candidate = candidate.substring(0, candidate.length() - 1);
        }
        if (candidate.isEmpty()) return null;

        try {
            URI uri = URI.create(candidate);
            String scheme = uri.getScheme();
            if (scheme == null || uri.getHost() == null) return null;

            String normalisedScheme = scheme.toLowerCase(Locale.ROOT);
            if (!normalisedScheme.equals("http") && !normalisedScheme.equals("https")) {
                return null;
            }

            StringBuilder normalised = new StringBuilder()
                    .append(normalisedScheme)
                    .append("://")
                    .append(uri.getHost().toLowerCase(Locale.ROOT));
            if (uri.getPort() != -1) {
                normalised.append(':').append(uri.getPort());
            }
            return normalised.toString();
        } catch (IllegalArgumentException invalid) {
            return null;
        }
    }
}
