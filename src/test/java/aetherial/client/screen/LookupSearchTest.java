package aetherial.client.screen;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LookupSearchTest {
    @Test
    void wordsCanMatchTheTranslatedNameAndNamespaceTogether() {
        assertTrue(LookupSearch.matches("  minecraft ostrosc  ", "Ostrosc", "minecraft:sharpness"));
        assertFalse(LookupSearch.matches("aetherial ostrosc", "Ostrosc", "minecraft:sharpness"));
        assertTrue(LookupSearch.matches("", "Sharpness", "minecraft:sharpness"));
    }

    @Test
    void idsRemainSearchableUnderTurkishLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertTrue(LookupSearch.matches("SIPHON", "Siphon", "aetherial:siphon"));
        } finally {
            Locale.setDefault(previous);
        }
    }
}
