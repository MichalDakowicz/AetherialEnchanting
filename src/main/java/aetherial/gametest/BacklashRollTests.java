package aetherial.gametest;

import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

import aetherial.enchant.AeBacklashDice;

/**
 * Is the backlash's coin the one {@link AeBacklashDice} is holding?
 *
 * <p>Every other gametest in this mod is written as though a backlash cannot happen to it, and until the dice
 * existed that was a hope rather than a fact — see {@code AeBacklashDice} for the intermittent, never
 * reproducible failure that came of it. These two cases are what turns the hope into something the suite
 * checks: that the hold is installed, and that it is the thing the handler actually consults.
 *
 * <h2>Looting, of all things</h2>
 *
 * <p>The enchantment is chosen for what its backlash <i>does not</i> do. Section 7 gives Looting
 * {@code CONSUME_DROP} on a melee attack, and that consequence is carried entirely by the cancellation —
 * {@code BacklashEffects.apply} has nothing to run for it. Every other action leads somewhere a mock player
 * cannot follow: a block break always slips, and a slip adds a mob effect, and
 * {@code ServerPlayer.onEffectAdded} sends a packet down a connection a {@code makeMockServerPlayer} does not
 * have. So Looting is the one row that can be fired in a gametest and observed without touching anything the
 * mock is missing.
 *
 * <p>Looting V rather than III: Looting's timing is the default, {@code over_cap}, so only a level past
 * vanilla's three is dangerous at all. Its ceiling ships as five. A case written at III would pass with the
 * dice held either way and prove nothing.
 */
public final class BacklashRollTests {
    /** Where the target stands. Anywhere clear; nothing here cares about the block under it. */
    private static final BlockPos TARGET = new BlockPos(0, 1, 0);

    /** Two past vanilla's cap of three, and at the ceiling the mod ships for it. */
    private static final int LOOTING_LEVEL = 5;

    private BacklashRollTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "backlash_is_held_off_for_the_whole_gametest_server",
            BacklashRollTests::heldOffByDefault);
        AeGameTest.register(event, "backlash_cancels_the_swing_when_the_dice_say_it_fires",
            BacklashRollTests::firesWhenForced);
    }

    /**
     * The regression test, and the one that matters for the glitch this file came from.
     *
     * <p>Asserts the hold <b>by identity</b> before asserting the behaviour, and that order is deliberate.
     * Behaviour alone would be a weak test: with the hold removed an over-cap Looting swing still goes through
     * nine times in ten, so a falsification run would fail rarely and randomly — which is the exact shape of
     * the bug, reproduced in the test meant to catch it. Checking the field first fails every single time the
     * install is removed, which is what a falsifiable test has to do. The swing is then still worth making: it
     * is what proves the field is the one the handler reads.
     */
    private static void heldOffByDefault(GameTestHelper helper) {
        if (AeBacklashDice.heldRolls() != AeBacklashDice.NEVER) {
            helper.fail(Component.literal(
                "the gametest server is not holding the backlash dice, so every case here rolls for real"));
        }

        if (swingIsCancelled(helper)) {
            helper.fail(Component.literal("a backlash fired while the dice were held to never"));
        }
        helper.succeed();
    }

    /**
     * The other half: held to always, the same swing fizzles.
     *
     * <p>Without this the first case would be satisfied by a handler that had stopped rolling altogether, and
     * a mod whose backlash silently never fires would pass its own suite.
     *
     * <p>Restores <b>whatever was held before</b> rather than releasing, because releasing would hand every
     * case scheduled after this one back to the live random — putting the original bug back, from inside the
     * test written to prevent it.
     */
    private static void firesWhenForced(GameTestHelper helper) {
        DoubleSupplier previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            if (!swingIsCancelled(helper)) {
                helper.fail(Component.literal(
                    "the swing went through with the dice forced, so the handler is not reading them"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    /**
     * Tells the mod that a player just swung an over-cap Looting sword at something, and reports whether the
     * mod stopped the swing.
     *
     * <p>Posts the event directly, the same trick {@code UtilityPowerTests} uses and for the same reason: a
     * real swing through {@code Player.attack} drags in the attack cooldown, sweeping and criticals, none of
     * which this is about. The handler listens to {@code AttackEntityEvent} and nothing else, so posting one
     * is the whole of the seam under test.
     */
    private static boolean swingIsCancelled(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, lootingSword(helper));

        Zombie target = helper.spawn(EntityTypes.ZOMBIE, TARGET);
        AttackEntityEvent event = new AttackEntityEvent(player, target);
        NeoForge.EVENT_BUS.post(event);
        return event.isCanceled();
    }

    /** A sword carrying Looting two levels past the cap vanilla will grant it. */
    private static ItemStack lootingSword(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        Holder<Enchantment> looting = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING);
        sword.enchant(looting, LOOTING_LEVEL);
        return sword;
    }
}
