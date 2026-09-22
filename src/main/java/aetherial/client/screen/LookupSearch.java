package aetherial.client.screen;

import java.util.Locale;

/** Search ids as well as translated names, without making the OS locale change which entries can be found. */
public final class LookupSearch {
    private LookupSearch() {}

    public static boolean matches(String query, String name, String id) {
        String haystack = (name + " " + id).toLowerCase(Locale.ROOT);
        for (String word : query.strip().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!haystack.contains(word)) {
                return false;
            }
        }
        return true;
    }
}
