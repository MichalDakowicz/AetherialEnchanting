package aetherial.gametest;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.GrindstoneEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.GrindstoneXp;

/**
 * A grindstone pays more, in a running world.
 *
 * <p>{@code GrindstoneXpTest} covers the multipliers and the rounding. What it cannot see is whether
 * {@code AeGrindstoneHandler} is on the bus, whether it reads the stacks the grindstone really holds, and whether
 * an enchanted <b>book</b> — the commonest thing anyone grinds — is counted at all. Those need a real
 * {@code GrindstoneMenu} taking a real output, which is what these drive.
 *
 * <p><b>The payout is read from the event, not counted from orbs.</b> {@code ExperienceOrb.award} merges orbs
 * that land together by bumping a private {@code count} with no getter, so summing {@code getValue} over the
 * orbs in the room under-reads exactly the amounts this test cares about. Two probes on the bus bracket the
 * handler instead: one at {@link EventPriority#HIGHEST} sees vanilla's roll before it, one at
 * {@link EventPriority#LOWEST} sees what will be awarded after. {@code CommonHooks.onGrindstoneTake} awards
 * {@code getXp()} once every listener is done, so the second probe is the payout.
 *
 * <p><b>Vanilla's roll is random, so nothing here asserts a figure.</b> Each case asserts the paid amount
 * against <i>that case's own roll</i> scaled by the expected ratio, which holds for every roll and needs no
 * seed. Written against the {@link GrindstoneXp} constants, not their values, so retuning does not fail them.
 */
public final class GrindstoneXpTests {
    private GrindstoneXpTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "grindstone_pays_the_base_rate_for_ordinary_enchantments",
            GrindstoneXpTests::ordinary);
        AeGameTest.register(event, "grindstone_pays_the_higher_rate_only_for_levels_past_the_cap",
            GrindstoneXpTests::pastTheCap);
        AeGameTest.register(event, "grindstone_pays_the_higher_rate_for_our_own_enchantments",
            GrindstoneXpTests::ours);
        AeGameTest.register(event, "grindstone_counts_an_enchanted_book", GrindstoneXpTests::book);
        AeGameTest.register(event, "grindstone_still_pays_nothing_for_a_curse", GrindstoneXpTests::curseOnly);
    }

    private static void ordinary(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        Holder<Enchantment> sharpness = holder(helper, Enchantments.SHARPNESS);
        sword.enchant(sharpness, sharpness.value().getMaxLevel());

        Payout payout = grind(helper, sword);
        expectRatio(helper, payout, GrindstoneXp.BASE_MULTIPLIER, "sharpness at its vanilla cap");
        helper.succeed();
    }

    /** The no-cliff rule end to end: only the borrowed levels' share is priced at the higher rate. */
    private static void pastTheCap(GameTestHelper helper) {
        Holder<Enchantment> sharpness = holder(helper, Enchantments.SHARPNESS);
        int cap = sharpness.value().getMaxLevel();
        int level = cap + 2;
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, level);
        if (EnchantmentHelper.getEnchantmentsForCrafting(sword).getLevel(sharpness) != level) {
            helper.fail(Component.literal("the setup did not hold an over-cap level"));
        }

        int total = sharpness.value().getMinCost(level);
        int atCap = sharpness.value().getMinCost(cap);
        double weighted = atCap * GrindstoneXp.BASE_MULTIPLIER + (total - atCap) * GrindstoneXp.AETHERIAL_MULTIPLIER;

        Payout payout = grind(helper, sword);
        expectRatio(helper, payout, weighted / total, "sharpness " + level + " (cap " + cap + ")");
        helper.succeed();
    }

    private static void ours(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, AeEnchantments.SIPHON), 1);

        Payout payout = grind(helper, sword);
        expectRatio(helper, payout, GrindstoneXp.AETHERIAL_MULTIPLIER, "siphon");
        helper.succeed();
    }

    /**
     * A book keeps its enchantments in a different component, and vanilla's own sum reads it through
     * {@code getEnchantmentsForCrafting}. A handler that read the plain component would pay a book at vanilla's
     * rate and every other input at ours — a bug that looks like a balance opinion rather than a defect.
     */
    private static void book(GameTestHelper helper) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        Holder<Enchantment> sharpness = holder(helper, Enchantments.SHARPNESS);
        book.enchant(sharpness, sharpness.value().getMaxLevel());
        if (EnchantmentHelper.getEnchantmentsForCrafting(book).isEmpty()) {
            helper.fail(Component.literal("the setup did not put the enchantment on the book"));
        }

        Payout payout = grind(helper, book);
        expectRatio(helper, payout, GrindstoneXp.BASE_MULTIPLIER, "an enchanted book");
        helper.succeed();
    }

    /** Vanilla leaves curses on the item and pays nothing for them; a multiplier of nothing is nothing. */
    private static void curseOnly(GameTestHelper helper) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(holder(helper, Enchantments.BINDING_CURSE), 1);

        Payout payout = grind(helper, helmet);
        if (payout.rolled() != 0 || payout.paid() != 0) {
            helper.fail(Component.literal("a curse was paid for: vanilla rolled " + payout.rolled()
                + " and the grindstone awarded " + payout.paid()));
        }
        helper.succeed();
    }

    /** Vanilla's roll before our handler, and the amount awarded after every listener has had it. */
    private record Payout(int rolled, int paid) {}

    /**
     * Puts one stack in a real grindstone and takes its output.
     *
     * <p>Two probes rather than one because the second alone cannot tell "we multiplied" from "vanilla rolled
     * high". Both are removed in a {@code finally}: they are static bus registrations, and a probe left behind by
     * a failed case would overwrite the next case's numbers with its own.
     */
    private static Payout grind(GameTestHelper helper, ItemStack input) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        GrindstoneMenu menu = new GrindstoneMenu(0, player.getInventory(),
            ContainerLevelAccess.create(helper.getLevel(), pos));
        menu.getSlot(GrindstoneMenu.INPUT_SLOT).set(input);

        AtomicInteger rolled = new AtomicInteger(Integer.MIN_VALUE);
        AtomicInteger paid = new AtomicInteger(Integer.MIN_VALUE);
        Consumer<GrindstoneEvent.OnTakeItem> before = e -> rolled.set(e.getXp());
        Consumer<GrindstoneEvent.OnTakeItem> after = e -> paid.set(e.getXp());
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, before);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, after);
        try {
            menu.getSlot(GrindstoneMenu.RESULT_SLOT).onTake(player, menu.getSlot(GrindstoneMenu.RESULT_SLOT).getItem());
        } finally {
            NeoForge.EVENT_BUS.unregister(before);
            NeoForge.EVENT_BUS.unregister(after);
        }

        if (rolled.get() == Integer.MIN_VALUE || paid.get() == Integer.MIN_VALUE) {
            helper.fail(Component.literal("the grindstone never posted OnTakeItem; taking the output did nothing"));
        }
        return new Payout(rolled.get(), paid.get());
    }

    /** Within one point either side, because the handler rounds and this recomputes the product a second way. */
    private static void expectRatio(GameTestHelper helper, Payout payout, double ratio, String what) {
        if (payout.rolled() <= 0) {
            helper.fail(Component.literal(what + ": vanilla rolled " + payout.rolled() + ", so there was nothing to scale"));
        }
        double expected = payout.rolled() * ratio;
        if (Math.abs(payout.paid() - expected) > 1.0) {
            helper.fail(Component.literal(what + ": vanilla rolled " + payout.rolled() + ", expected about "
                + expected + " at a ratio of " + ratio + ", the grindstone awarded " + payout.paid()));
        }
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
