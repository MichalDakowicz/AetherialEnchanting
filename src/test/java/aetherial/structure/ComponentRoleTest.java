package aetherial.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The role-to-curve pairing, tested without a game.
 *
 * <p>Worth testing despite being a table of constants, because <b>getting it wrong fails silently</b>. A role
 * put on the power curve by mistake would make a library shrink when somebody hung a lantern near it, and a
 * role put on the capacity curve would make that component escape diminishing returns entirely — an arms race
 * section 14 explicitly rules out. Neither throws, neither logs, and both look like a balance complaint rather
 * than a bug. The assertions below are the sentences section 14 actually states.
 */
class ComponentRoleTest {
    @Test
    @DisplayName("puts the shelf, and only the shelf, on the capacity curve")
    void onlyTheShelfStores() {
        assertEquals(ComponentRole.Contribution.CAPACITY, ComponentRole.SHELF.contribution());

        for (ComponentRole role : ComponentRole.values()) {
            if (role != ComponentRole.SHELF) {
                assertNotEquals(ComponentRole.Contribution.CAPACITY, role.contribution(),
                        role + " is not the library, so its count must not be linear and undimmed");
            }
        }
    }

    @Test
    @DisplayName("dims everything except storage")
    void dimmingFollowsTheCurve() {
        // The settled reading of sections 2 and 14 together: dimming is a rule about what a component
        // contributes, and a shelf's capacity is not that kind of quantity. A shelf walled in on every side
        // holds its full share; a candle behind a wall is as much use to the room as anything else behind one.
        assertFalse(ComponentRole.SHELF.isDimmedByObstruction());
        for (ComponentRole role : ComponentRole.values()) {
            if (role != ComponentRole.SHELF) {
                assertTrue(role.isDimmedByObstruction(), role + " is not storage, so obstruction must dim it");
            }
        }
    }

    @Test
    @DisplayName("lets the cheap tier improve a ritual without ever unlocking one")
    void ambienceUnlocksNothing() {
        // The line between ambience and every other role, and the reason PROCESS is not just POWER: a hall of
        // candles must never stand in for a Brazier. Section 14's progression depends on it.
        assertEquals(ComponentRole.Contribution.PROCESS, ComponentRole.AMBIENCE.contribution());
        assertFalse(ComponentRole.AMBIENCE.unlocksCapability());

        for (ComponentRole role : ComponentRole.values()) {
            if (role != ComponentRole.AMBIENCE) {
                assertTrue(role.unlocksCapability(), role + " is an operation component and must unlock one");
            }
        }
    }

    @Test
    @DisplayName("marks the cheap tier as the one role this mod registers no block for")
    void onlyAmbienceHasNoBlock() {
        // Vanilla's amethyst, candles and lanterns are not ours to own, which is the reason the scan reads
        // tags at all rather than block identity.
        assertFalse(ComponentRole.AMBIENCE.hasOwnBlock());
        for (ComponentRole role : ComponentRole.values()) {
            if (role != ComponentRole.AMBIENCE) {
                assertTrue(role.hasOwnBlock(), role + " is one of ours and needs a block registered for it");
            }
        }
    }

    @Test
    @DisplayName("gives every role a distinct name, since the name is also a block id and a tag path")
    void namesAreUniqueAndUsable() {
        long distinct = Arrays.stream(ComponentRole.values())
                .map(ComponentRole::componentName)
                .collect(Collectors.toUnmodifiableSet())
                .size();
        assertEquals(ComponentRole.values().length, distinct);

        for (ComponentRole role : ComponentRole.values()) {
            // An identifier path may hold only these characters. A role whose name broke the rule would throw
            // at registration, which is a crash on startup rather than something a test has to catch -- but it
            // would throw a long way from the typo, so it is caught here instead.
            assertTrue(role.componentName().matches("[a-z0-9_]+"),
                    role + " has a name that is not a legal identifier path: " + role.componentName());
            assertNotEquals("", role.componentName());
        }
    }
}
