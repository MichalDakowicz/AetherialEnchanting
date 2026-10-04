package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * Section 7's backlash table, tested without a game.
 *
 * <p>The test that earns this file is {@link Coverage}: a missing row is <b>invisible at runtime</b>. An
 * enchantment with a ceiling but no consequence is simply never rolled, so the mod reads as working — the
 * levels are there, the item is fine — and the danger the whole design rests on quietly does not exist for
 * that one enchantment. Nothing else in the mod would report it.
 */
class BacklashFlavourTest {
    @Nested
    @DisplayName("coverage")
    class Coverage {
        /**
         * Everything the mod makes dangerous must have a consequence, and nothing else may have one.
         *
         * <p>There are two ways to become dangerous and the table has to cover both. Section 7's thirteen
         * ship a <b>ceiling</b> and are dangerous once pushed past it. Section 9's four native powers and Vision
         * ship a <b>backlash timing</b> of {@code base} and are dangerous at levels the game itself would grant.
         * An enchantment in neither set is not the mod's business; one in either set with no row here is a danger
         * that silently does not exist, because a firing that cannot be explained is never rolled.
         *
         * <p>Both halves are read off the shipped datapack files rather than from a list written here. A list
         * would be a second copy of the thing being checked, and it would drift.
         */
        @Test
        @DisplayName("matches the enchantments the mod makes dangerous, exactly")
        void coversEveryDangerousEnchantment() throws Exception {
            Set<String> dangerous = new TreeSet<>();
            dangerous.addAll(idsIn("src/main/resources/data/minecraft/aetherial/enchantment_ceiling",
                    "minecraft"));
            dangerous.addAll(idsIn("src/main/resources/data/aetherial/aetherial/enchantment_backlash",
                    "aetherial"));

            assertEquals(dangerous, new TreeSet<>(BacklashFlavour.covered()),
                    "the table and the shipped datapack files disagree about what is dangerous");
        }

        /** The enchantment ids one shipped registry directory declares, taken from the file names. */
        private static Set<String> idsIn(String directory, String namespace) throws Exception {
            Path path = Path.of(directory);
            assertTrue(Files.isDirectory(path),
                    directory + " moved; this test reads it to know what must be covered");

            try (var files = Files.list(path)) {
                return files
                        .map(entry -> entry.getFileName().toString())
                        .filter(name -> name.endsWith(".json"))
                        .map(name -> namespace + ":" + name.substring(0, name.length() - ".json".length()))
                        .collect(Collectors.toCollection(TreeSet::new));
            }
        }

        @Test
        @DisplayName("leaves Mending out, which section 7 excludes by construction")
        void excludesMending() {
            // Not an omission to be tidied up: Mending is the thing the integrity pool routes around, so giving
            // it a consequence would be the first step back toward the design the pool exists to prevent.
            assertTrue(BacklashFlavour.forEnchantment("minecraft:mending").isEmpty());
        }
    }

    @Nested
    @DisplayName("scoping a consequence to a use")
    class Scoping {
        @Test
        @DisplayName("keeps a chestplate's backlash off a sword swing")
        void protectionOnlyOnIncomingDamage() {
            // The case this whole enum exists for. Protection's consequence is that an incoming hit lands
            // unreduced; rolling it on a swing would fizzle the swing for a reason no player could work out.
            assertTrue(BacklashFlavour.appliesTo("minecraft:protection", BacklashAction.INCOMING_DAMAGE));
            assertFalse(BacklashFlavour.appliesTo("minecraft:protection", BacklashAction.MELEE_ATTACK));
            assertFalse(BacklashFlavour.appliesTo("minecraft:protection", BacklashAction.BLOCK_BREAK));
        }

        @Test
        @DisplayName("blinds Vision only on incoming damage")
        void visionOnlyOnIncomingDamage() {
            assertEquals(BacklashFlavour.VISION_BLACKOUT,
                    BacklashFlavour.forEnchantment("aetherial:vision").orElseThrow().flavour());
            assertTrue(BacklashFlavour.appliesTo("aetherial:vision", BacklashAction.INCOMING_DAMAGE));
            assertFalse(BacklashFlavour.appliesTo("aetherial:vision", BacklashAction.MELEE_ATTACK));
            assertFalse(BacklashFlavour.appliesTo("aetherial:vision", BacklashAction.BLOCK_BREAK));
        }

        @Test
        @DisplayName("splits Fortune and Looting by action although they share a consequence")
        void fortuneAndLootingShareAFlavourNotAnAction() {
            // The pair that forced the action onto the row rather than onto the flavour. Both consume the drop;
            // Fortune's comes off a block and Looting's off a mob.
            assertEquals(BacklashFlavour.CONSUME_DROP,
                    BacklashFlavour.forEnchantment("minecraft:fortune").orElseThrow().flavour());
            assertEquals(BacklashFlavour.CONSUME_DROP,
                    BacklashFlavour.forEnchantment("minecraft:looting").orElseThrow().flavour());

            assertTrue(BacklashFlavour.appliesTo("minecraft:fortune", BacklashAction.BLOCK_BREAK));
            assertFalse(BacklashFlavour.appliesTo("minecraft:fortune", BacklashAction.MELEE_ATTACK));

            assertTrue(BacklashFlavour.appliesTo("minecraft:looting", BacklashAction.MELEE_ATTACK));
            assertFalse(BacklashFlavour.appliesTo("minecraft:looting", BacklashAction.BLOCK_BREAK));
        }

        @Test
        @DisplayName("lets Unbreaking backlash on item uses, but not derived arrow impacts or ore reveals")
        void unbreakingCoversItemUses() {
            for (BacklashAction action : BacklashAction.values()) {
                assertEquals(action != BacklashAction.PROJECTILE_REDIRECT && action != BacklashAction.ORE_REVEAL,
                    BacklashFlavour.appliesTo("minecraft:unbreaking", action), action.toString());
            }
        }

        @Test
        @DisplayName("refuses an enchantment it has never heard of, on every action")
        void unknownEnchantmentIsNeverDangerous() {
            // The safe direction, matching BacklashTiming.DEFAULT: a datapack that files a ceiling for
            // something this table does not know extends it without making it dangerous. Fizzling a swing with
            // no explanation is worse than not fizzling it.
            for (BacklashAction action : BacklashAction.values()) {
                assertFalse(BacklashFlavour.appliesTo("somemod:whatever", action));
            }
        }

        @Test
        @DisplayName("does not let another mod's enchantment inherit a vanilla consequence by name")
        void keysOnTheFullIdNotThePath() {
            assertTrue(BacklashFlavour.forEnchantment("somemod:sharpness").isEmpty());
        }
    }

    @Nested
    @DisplayName("the drain")
    class Drain {
        @Test
        @DisplayName("costs nothing when nothing fired")
        void isZeroForNoFirings() {
            assertEquals(0, BacklashChance.drain(0, false));
            assertEquals(0, BacklashChance.drain(0, true));
        }

        @Test
        @DisplayName("charges per firing, so two borrowed enchantments run a pool dry faster")
        void scalesWithFiringCount() {
            // The only place the extra roll is allowed to show up: section 8 makes the fizzle happen once
            // however many fired, because tempo cannot be spent twice.
            assertTrue(BacklashChance.drain(2, false) > BacklashChance.drain(1, false));
        }

        @Test
        @DisplayName("doubles when Unbreaking is one of the firings")
        void doublesForUnbreaking() {
            assertEquals(2 * BacklashChance.drain(1, false), BacklashChance.drain(1, true));
        }
    }
}
