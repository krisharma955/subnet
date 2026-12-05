package com.k955.subnet.Util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.function.Predicate;
import java.util.regex.Pattern;

public class UsernameGenerator {

    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^a-z0-9]");

    public static String generateUniqueUsername(String name, String email, Predicate<String> exists) {
        String base = generateUsername(name, email);
        String username = base;

        int suffix = 1;

        while (exists.test(username)) {
            username = base + suffix++;
        }

        return username;
    }

    public static String generateUsername(String name, String email) {

        String normalizedName = normalize(name);
        String emailUsername = extractEmailUsername(email);

        String base;

        if (!normalizedName.isBlank()) {
            base = normalizedName;
        } else if (!emailUsername.isBlank()) {
            base = emailUsername;
        } else {
            base = "user";
        }

        // Use email username if the name is unavailable.
        if (base.length() < 3 && !emailUsername.isBlank()) {
            base = emailUsername;
        }

        return base;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return "";
        }

        return NON_ALPHANUMERIC.matcher(
                Normalizer.normalize(value, Normalizer.Form.NFD)
                        .replaceAll("\\p{M}", "")
                        .toLowerCase(Locale.ROOT)
        ).replaceAll("");
    }

    private static String extractEmailUsername(String email) {
        if (email == null || !email.contains("@")) {
            return "";
        }

        return normalize(email.substring(0, email.indexOf("@")));
    }

}
