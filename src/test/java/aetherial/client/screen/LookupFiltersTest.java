package aetherial.client.screen;

import org.junit.jupiter.api.Test;

import static aetherial.client.screen.LookupFilters.*;
import static org.junit.jupiter.api.Assertions.*;

class LookupFiltersTest {
    @Test
    void categoryIsIndependentOfOriginTierCarrierAndAccess() {
        // The filter has no level input, so an over-cap Minecraft enchantment retains this category.
        assertTrue(matches(Category.STANDARD, Carrier.BOOK, Access.ORDINARY, Origin.MINECRAFT,
            "minecraft", false, false, true));
        assertFalse(matches(Category.AETHERIAL, Carrier.BOOK, Access.ORDINARY, Origin.MINECRAFT,
            "minecraft", false, false, true));
        assertTrue(matches(Category.AETHERIAL, Carrier.RUNE, Access.ALTAR_ONLY, Origin.AETHERIAL,
            "aetherial", true, true, false));
        assertTrue(matches(Category.STANDARD, Carrier.BOOK, Access.ALTAR_ONLY, Origin.AETHERIAL,
            "aetherial", false, false, false));
        assertTrue(matches(Category.AETHERIAL, Carrier.BOOK, Access.ORDINARY, Origin.AETHERIAL,
            "aetherial", true, false, true));
        assertFalse(matches(Category.AETHERIAL, Carrier.BOOK, Access.ALTAR_ONLY, Origin.AETHERIAL,
            "aetherial", true, false, true));
    }

    @Test
    void unrelatedFacetsCanBeChangedWithoutChangingOtherMatches() {
        assertTrue(matches(Category.ALL, Carrier.ALL, Access.ALL, Origin.OTHER,
            "example", false, false, false));
        assertFalse(matches(Category.ALL, Carrier.ALL, Access.ALL, Origin.AETHERIAL,
            "example", false, false, false));
        assertFalse(matches(Category.ALL, Carrier.RUNE, Access.ALL, Origin.ALL,
            "example", false, false, false));
        assertTrue(matches(Category.ALL, Carrier.BOOK, Access.ALL, Origin.ALL,
            "example", false, false, false));
    }
}
