package aetherial.gametest;

import java.util.function.DoubleSupplier;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.BacklashAction;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.integrity.AeIntegrityHandler;
import aetherial.integrity.Integrity;
import aetherial.integrity.PoolSize;

/**
 * Does an item get the pool it has earned, lose it when it has not, and actually spend it?
 *
 * <p>These need a game for one reason: <b>"dangerous" is a datapack registry lookup</b>. Whether an enchantment
 * can backlash at base level is {@code enchantment_backlash}, and whether a level is past the cap needs the
 * enchantment's own definition — so {@code AeIntegrityGrant} cannot be unit-tested even though the arithmetic
 * behind it, {@link PoolSize}, can.
 *
 * <p><b>The pair that matters is grant and revoke.</b> Until now nothing granted a pool at all, so the bar and
 * the tooltip figure were reachable only through a hand-written {@code /give} — which meant
 * {@code AeIntegrity.spend}'s own javadoc, "a backlash fires only on an over-cap item, which always has one",
 * described an intention rather than the running game. The revoking half is equally load-bearing: an inert pool
 * draws a bar on an ordinary item forever.
 *
 * <p><b>The drain case holds the dice.</b> Section 8 forbids certainty, so a test that swung until a backlash
 * happened would be a test that sometimes does not — {@link AeBacklashDice#ALWAYS} is the seam PR #10 built for
 * exactly this, and it is the only faked step.
 */
public final class IntegrityGrantTests {
    private IntegrityGrantTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "integrity_pool_appears_on_an_over_cap_enchantment",
            IntegrityGrantTests::grantsForOverCap);
        AeGameTest.register(event, "integrity_pool_appears_on_a_base_timed_enchantment",
            IntegrityGrantTests::grantsForBaseTimed);
        AeGameTest.register(event, "integrity_pool_is_refused_to_a_harmless_item",
            IntegrityGrantTests::refusesTheHarmless);
        AeGameTest.register(event, "integrity_pool_is_taken_back_when_nothing_dangerous_remains",
            IntegrityGrantTests::revokesWhenSafe);
        AeGameTest.register(event, "integrity_pool_widens_without_refilling",
            IntegrityGrantTests::widensWithoutRefilling);
        AeGameTest.register(event, "integrity_is_actually_spent_by_a_backlash",
            IntegrityGrantTests::backlashSpendsIt);
        AeGameTest.register(event, "carried_loot_gets_integrity_without_a_brazier",
            IntegrityGrantTests::carriedLootGetsPool);
    }

    private static void grantsForOverCap(GameTestHelper helper) {
        // Sharpness VII against a vanilla cap of V is depth 2, and its ceiling of 7 is what makes the level
        // legal for the altar to have created in the first place.
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 7);
        AeIntegrityGrant.ensureFor(access(helper), sword);

        Integrity pool = AeIntegrity.on(sword).orElse(null);
        if (pool == null) {
            helper.fail(Component.literal("an over-cap sword was given no pool at all"));
            return;
        }
        if (pool.max() != PoolSize.forDepths(2)) {
            helper.fail(Component.literal("the pool is " + pool.max()
                + " rather than the " + PoolSize.forDepths(2) + " a depth of 2 earns"));
        }
        if (!pool.isFull()) {
            helper.fail(Component.literal("a freshly granted pool is not full: " + pool));
        }
        helper.succeed();
    }

    private static void grantsForBaseTimed(GameTestHelper helper) {
        // Siphon declares BacklashTiming.BASE, so it is dangerous at a level vanilla itself would grant and its
        // depth past cap is zero. This is the case PoolSize.BASE exists for: a purely depth-scaled size would
        // give it nothing, which Integrity clamps into a permanent depleted state.
        ItemStack sword = enchanted(helper, AeEnchantments.SIPHON, 1);
        AeIntegrityGrant.ensureFor(access(helper), sword);

        Integrity pool = AeIntegrity.on(sword).orElse(null);
        if (pool == null || pool.max() <= 0) {
            helper.fail(Component.literal("a base-timed enchantment at level one earned no pool: " + pool));
        }
        helper.succeed();
    }

    private static void refusesTheHarmless(GameTestHelper helper) {
        // Sharpness V is at its vanilla cap and declares no base timing, so nothing about it can backlash. An
        // ordinary enchanted sword must not grow a second bar.
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 5);
        AeIntegrityGrant.ensureFor(access(helper), sword);

        if (AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("a vanilla-legal Sharpness V sword was given a pool"));
        }
        helper.succeed();
    }

    private static void revokesWhenSafe(GameTestHelper helper) {
        RegistryAccess access = access(helper);
        ItemStack sword = enchanted(helper, AeEnchantments.SIPHON, 1);
        AeIntegrityGrant.ensureFor(access, sword);

        if (!AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("nothing was granted, so there is nothing to revoke"));
            return;
        }

        // What extraction does: the enchantment comes off entirely. AeIntegrity.clear's own javadoc gives the
        // reason this has to follow -- an inert pool would draw a bar on an ordinary item forever.
        sword.remove(DataComponents.ENCHANTMENTS);
        AeIntegrityGrant.ensureFor(access, sword);

        if (AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("the pool survived the enchantment coming off"));
        }
        helper.succeed();
    }

    private static void widensWithoutRefilling(GameTestHelper helper) {
        RegistryAccess access = access(helper);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);
        AeIntegrityGrant.ensureFor(access, sword);

        int narrow = AeIntegrity.on(sword).orElseThrow().max();
        AeIntegrity.spend(sword, 5);
        int left = AeIntegrity.on(sword).orElseThrow().current();

        // One level deeper, so the pool it has earned is bigger than the one it has.
        sword.enchant(holder(helper, Enchantments.SHARPNESS), 7);
        AeIntegrityGrant.ensureFor(access, sword);

        Integrity widened = AeIntegrity.on(sword).orElseThrow();
        if (widened.max() <= narrow) {
            helper.fail(Component.literal("a deeper level did not widen the pool: still " + widened.max()));
        }
        if (widened.current() != left) {
            helper.fail(Component.literal("widening refilled the pool: " + left + " became " + widened.current()
                + ", which would make the altar's repair service free"));
        }
        helper.succeed();
    }

    /**
     * The half of this the user asked for in so many words: using the item actually lowers it.
     *
     * <p>Section 8 spends integrity on a <b>backlash</b> and on nothing else — not on every use, which would be
     * durability wearing a second name and is the reading §8 rejected when it made integrity a second pool. So
     * what is asserted is that a firing takes points, and the dice are held to make one certain.
     *
     * <p>It also covers the roll's own grant: the sword goes in with <b>no pool at all</b>, so if the roll did
     * not create one there would be nothing to spend and nothing to measure.
     */
    private static void backlashSpendsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 7);

        if (AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("the sword already had a pool, so the roll's own grant is untested"));
        }

        DoubleSupplier previous = AeBacklashDice.heldRolls();
        AeBacklashRoll.Outcome outcome;
        try {
            AeBacklashDice.hold(AeBacklashDice.ALWAYS);
            outcome = AeBacklashRoll.roll(level.registryAccess(), sword, BacklashAction.MELEE_ATTACK,
                AeBacklashDice.of(level));
        } finally {
            // Put the server's own hold back, whatever happened. Leaving ALWAYS installed would make every
            // other case in the suite backlash on every swing, which is the intermittent failure PR #10 spent
            // a session finding.
            AeBacklashDice.hold(previous);
        }

        if (!outcome.fizzles()) {
            helper.fail(Component.literal("a held-certain roll did not fire"));
            return;
        }
        if (outcome.integritySpent() <= 0) {
            helper.fail(Component.literal("the backlash fired and spent nothing"));
        }

        Integrity pool = AeIntegrity.on(sword).orElse(null);
        if (pool == null) {
            helper.fail(Component.literal("the roll spent a pool it never created"));
            return;
        }
        if (pool.isFull()) {
            helper.fail(Component.literal("the pool is still full after a backlash: " + pool));
        }
        helper.succeed();
    }

    private static void carriedLootGetsPool(GameTestHelper helper) {
        ItemStack foundSword = enchanted(helper, AeEnchantments.SIPHON, 1);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, foundSword);

        // No altar or Brazier is built here: the room gate governs what a player makes, while this sweep is
        // what lets loot act as the teaser section 14 promises instead of arriving already inert.
        AeIntegrityHandler.sweep(helper.getLevel(), player);

        Integrity pool = AeIntegrity.on(player.getInventory().getItem(0)).orElse(null);
        if (pool == null || pool.max() <= 0 || !pool.isFull()) {
            helper.fail(Component.literal("carried dangerous loot was not granted a fresh pool: " + pool));
        }
        helper.succeed();
    }

    private static ItemStack enchanted(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, key), level);
        return sword;
    }

    private static RegistryAccess access(GameTestHelper helper) {
        return helper.getLevel().registryAccess();
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
