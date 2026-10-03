package aetherial.gametest;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.enchant.EnchantingTab;
import aetherial.menu.AltarMenu;
import aetherial.registry.AeBlocks;
import aetherial.structure.ComponentRole;

/**
 * The altar's enchanting page, driven through its menu buttons.
 *
 * <p><b>With a player who is really in the world</b> ({@code makeMockServerPlayerInLevel}), because taking an
 * offer awards a stat and fires an advancement trigger, and a connectionless mock has neither to give. It is
 * removed from the server at the end of every case.
 *
 * <p><b>The room is five clear Braziers</b>: fifteen power at three each, which is vanilla's cap, so the top
 * offer's requirement is exactly thirty whatever the seed — {@code getEnchantmentCost} returns the larger of its
 * roll and twice the bookcases, and its roll cannot exceed thirty at fifteen. That makes the price rule testable
 * against a fixed number rather than against whatever the seed drew.
 */
public final class EnchantingTabTests {
    private static final BlockPos ALTAR = new BlockPos(2, 1, 2);

    private static final BlockPos[] BRAZIERS = {
        ALTAR.offset(2, 0, 0), ALTAR.offset(-2, 0, 0), ALTAR.offset(0, 0, 2), ALTAR.offset(0, 0, -2),
        ALTAR.offset(2, 0, 2)
    };

    private static final int TOP = 2;

    private EnchantingTabTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "enchanting_top_offer_costs_three_levels_at_thirty",
            (helper) -> withPlayer(helper, EnchantingTabTests::atThirty));
        AeGameTest.register(event, "enchanting_below_the_requirement_costs_the_premium",
            (helper) -> withPlayer(helper, EnchantingTabTests::premium));
        AeGameTest.register(event, "enchanting_draws_lapis_from_ritual_storage",
            (helper) -> withPlayer(helper, EnchantingTabTests::fromStorage));
        AeGameTest.register(event, "enchanting_refuses_without_the_levels",
            (helper) -> withPlayer(helper, EnchantingTabTests::refuses));
        AeGameTest.register(event, "enchanting_reroll_costs_three_lapis_and_moves_the_seed",
            (helper) -> withPlayer(helper, EnchantingTabTests::reroll));
        AeGameTest.register(event, "enchanting_the_offer_shown_is_the_offer_given",
            (helper) -> withPlayer(helper, EnchantingTabTests::shownIsGiven));
        AeGameTest.register(event, "a_vanilla_bookshelf_counts_as_ambience", EnchantingTabTests::bookshelf);
        AeGameTest.register(event, "enchanting_fourth_offer_waits_for_a_brazier", EnchantingTabTests::fourthNeedsBrazier);
        AeGameTest.register(event, "enchanting_fourth_offer_is_a_rite_that_costs_essence", 200,
            EnchantingTabTests::fourthRite);
        AeGameTest.register(event, "enchanting_fourth_offer_stops_when_its_brazier_goes", 200,
            EnchantingTabTests::fourthInterrupted);
        AeGameTest.register(event, "enchanting_fourth_offer_borrows_at_most_one_level", EnchantingTabTests::borrows);
    }

    private static void atThirty(GameTestHelper helper, ServerPlayer player) {
        AltarMenu menu = room(helper, player, 30, 3);
        if (menu.offerCost(TOP) != 30) {
            helper.fail(Component.literal("fifteen power gave a top requirement of " + menu.offerCost(TOP)));
        }
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | TOP);
        if (!enchanted(helper) || player.experienceLevel != 27 || menu.lapisInWell() != 0) {
            helper.fail(Component.literal("the top offer at level 30 left level " + player.experienceLevel
                + " and " + menu.lapisInWell() + " lapis, enchanted " + enchanted(helper)));
        }
        helper.succeed();
    }

    /** The dumped sentence: below thirty, the top offer still goes through, for five levels. */
    private static void premium(GameTestHelper helper, ServerPlayer player) {
        AltarMenu menu = room(helper, player, 10, 3);
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | TOP);
        if (!enchanted(helper) || player.experienceLevel != 10 - (TOP + 1 + EnchantingTab.PREMIUM)) {
            helper.fail(Component.literal("the top offer at level 10 left level " + player.experienceLevel));
        }
        helper.succeed();
    }

    /** The user's answer: an empty well draws on the room's ritual storage. */
    private static void fromStorage(GameTestHelper helper, ServerPlayer player) {
        BlockPos storagePos = ALTAR.offset(-2, 0, 2);
        helper.setBlock(storagePos, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(storagePos, RitualStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 5));

        AltarMenu menu = room(helper, player, 30, 0);
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | TOP);
        if (!enchanted(helper) || storage.stored(0).getCount() != 5 - EnchantingTab.lapisPrice(TOP)) {
            helper.fail(Component.literal("an empty well left " + storage.stored(0).getCount()
                + " lapis in storage, enchanted " + enchanted(helper)));
        }
        helper.succeed();
    }

    private static void refuses(GameTestHelper helper, ServerPlayer player) {
        AltarMenu menu = room(helper, player, 2, 3);
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | TOP);
        if (enchanted(helper) || player.experienceLevel != 2 || menu.lapisInWell() != 3) {
            helper.fail(Component.literal("a refused offer still took something"));
        }
        helper.succeed();
    }

    private static void reroll(GameTestHelper helper, ServerPlayer player) {
        AltarMenu menu = room(helper, player, 0, 2);
        int seed = player.getEnchantmentSeed();
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | AltarMenu.REROLL);
        if (player.getEnchantmentSeed() != seed || menu.lapisInWell() != 2) {
            helper.fail(Component.literal("a reroll went through on two lapis"));
        }

        menu.slots.get(AltarMenu.LAPIS_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, EnchantingTab.REROLL_LAPIS));
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | AltarMenu.REROLL);
        if (player.getEnchantmentSeed() == seed || menu.lapisInWell() != 0) {
            helper.fail(Component.literal("a paid reroll did not move the seed, or did not take the lapis"));
        }
        if (menu.enchantingSeed() != player.getEnchantmentSeed()) {
            helper.fail(Component.literal("the screen was not sent the new seed"));
        }
        helper.succeed();
    }

    /**
     * The list the screen draws is computed client-side from the synced seed and cost; this is the case that
     * holds it to what the server actually puts on the item.
     */
    private static void shownIsGiven(GameTestHelper helper, ServerPlayer player) {
        AltarMenu menu = room(helper, player, 30, 3);
        List<EnchantmentInstance> shown = menu.offer(TOP);
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | TOP);
        ItemStack item = altar(helper).item();
        for (EnchantmentInstance instance : shown) {
            if (item.getEnchantments().getLevel(instance.enchantment()) != instance.level()) {
                helper.fail(Component.literal("the offer shown " + shown + " is not what was given: "
                    + item.getEnchantments()));
            }
        }
        if (item.getEnchantments().size() != shown.size()) {
            helper.fail(Component.literal("the item took " + item.getEnchantments().size()
                + " enchantments where the offer showed " + shown.size()));
        }
        helper.succeed();
    }

    /** The user's answer for rituals: a vanilla bookshelf is ambience. Measured as a delta, for the neighbours. */
    private static void bookshelf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        AltarBlockEntity altar = altar(helper);
        int before = altar.survey(level).count(ComponentRole.AMBIENCE);
        helper.setBlock(ALTAR.offset(0, 0, 3), Blocks.BOOKSHELF);
        altar.invalidateSurvey();
        int after = altar.survey(level).count(ComponentRole.AMBIENCE);
        if (after != before + 1) {
            helper.fail(Component.literal("a bookshelf moved ambience from " + before + " to " + after));
        }
        helper.succeed();
    }

    /** No Brazier, no fourth offer — and vanilla's three are still there. */
    private static void fourthNeedsBrazier(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        AltarBlockEntity altar = altar(helper);
        altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        AltarMenu menu = (AltarMenu) altar.createMenu(9, player.getInventory(), player);
        if (menu.offerCost(TOP) <= 0 || menu.offerCost(EnchantingTab.FOURTH) != 0) {
            helper.fail(Component.literal("a Brazierless room offered " + menu.offerCost(TOP) + " / "
                + menu.offerCost(EnchantingTab.FOURTH)));
        }
        helper.succeed();
    }

    /**
     * The user's two answers together: the fourth offer is a quick rite at the altar, and it costs essence on top
     * of its four levels and four lapis. The item is untouched until the rite ends, and then carries exactly what
     * the page showed.
     */
    private static void fourthRite(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        AltarMenu menu = room(helper, player, 50, EnchantingTab.lapisPrice(EnchantingTab.FOURTH));
        aetherial.essence.AeEssence.setPoints(player, 500);
        List<EnchantmentInstance> shown = menu.offer(EnchantingTab.FOURTH);
        if (menu.offerCost(EnchantingTab.FOURTH) != 40 || shown.isEmpty()) {
            helper.fail(Component.literal("a full room's fourth offer was " + menu.offerCost(EnchantingTab.FOURTH)));
        }
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | EnchantingTab.FOURTH);
        if (!altar(helper).ritualRunning() || enchanted(helper)) {
            helper.fail(Component.literal("the fourth offer did not begin a rite, or landed at once"));
        }
        int ritualDuration = altar(helper).showing().timing().workTicks();
        helper.runAfterDelay(ritualDuration + 15, () -> {
            try {
                ItemStack item = altar(helper).item();
                for (EnchantmentInstance instance : shown) {
                    if (item.getEnchantments().getLevel(instance.enchantment()) != instance.level()) {
                        helper.fail(Component.literal("the rite gave " + item.getEnchantments() + " not " + shown));
                    }
                }
                if (aetherial.essence.AeEssence.balance(player) != 500 - EnchantingTab.FOURTH_ESSENCE) {
                    helper.fail(Component.literal("the rite left " + aetherial.essence.AeEssence.balance(player)
                        + " essence"));
                }
                if (player.experienceLevel != 50 - EnchantingTab.FOURTH_LEVELS) {
                    helper.fail(Component.literal("the rite left level " + player.experienceLevel));
                }
                if (menu.lapisInWell() != 0) {
                    helper.fail(Component.literal("the rite left " + menu.lapisInWell() + " lapis in the well"));
                }
                helper.succeed();
            } finally {
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
        });
    }

    /** The user's "required component removed": pulling the Braziers out stops the rite with the sword bare. */
    private static void fourthInterrupted(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        AltarMenu menu = room(helper, player, 50, EnchantingTab.lapisPrice(EnchantingTab.FOURTH));
        aetherial.essence.AeEssence.setPoints(player, 500);
        menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | EnchantingTab.FOURTH);
        helper.runAfterDelay(15, () -> {
            for (BlockPos brazier : BRAZIERS) {
                helper.setBlock(brazier, Blocks.AIR);
            }
        });
        int ritualDuration = altar(helper).showing().timing().workTicks();
        helper.runAfterDelay(ritualDuration + 15, () -> {
            try {
                if (enchanted(helper) || altar(helper).ritualRunning()) {
                    helper.fail(Component.literal("the rite went on without its Brazier"));
                }
                if (aetherial.essence.AeEssence.balance(player) <= 500 - EnchantingTab.FOURTH_ESSENCE) {
                    helper.fail(Component.literal("an interrupted rite took all of its essence"));
                }
                helper.succeed();
            } finally {
                helper.getLevel().getServer().getPlayerList().remove(player);
            }
        });
    }

    /**
     * Over two hundred seeds, the fourth offer borrows past the cap at least once, never by more than one level,
     * and never at all in a room whose Braziers reach nothing. Seeds are fixed, so this is the same run every time.
     */
    private static void borrows(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        int borrowed = 0;
        for (int seed = 0; seed < 200; seed++) {
            for (EnchantmentInstance instance : aetherial.enchant.AeEnchantingTable.offer(access, sword, seed,
                    EnchantingTab.FOURTH, 40, 1)) {
                int max = instance.enchantment().value().getMaxLevel();
                if (instance.level() > max + 1) {
                    helper.fail(Component.literal("the fourth offer borrowed two levels: " + instance));
                }
                if (instance.level() == max + 1) {
                    borrowed++;
                }
            }
            for (EnchantmentInstance instance : aetherial.enchant.AeEnchantingTable.offer(access, sword, seed,
                    EnchantingTab.FOURTH, 40, 0)) {
                if (instance.level() > instance.enchantment().value().getMaxLevel()) {
                    helper.fail(Component.literal("a room with no reach borrowed a level: " + instance));
                }
            }
        }
        if (borrowed == 0) {
            helper.fail(Component.literal("two hundred fourth offers never borrowed a level"));
        }
        helper.succeed();
    }

    private static AltarMenu room(GameTestHelper helper, ServerPlayer player, int levels, int lapis) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        for (BlockPos brazier : BRAZIERS) {
            helper.setBlock(brazier, AeBlocks.BRAZIER.get());
        }
        AltarBlockEntity altar = altar(helper);
        altar.invalidateSurvey();
        altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));

        player.getAbilities().instabuild = false;
        player.giveExperienceLevels(levels - player.experienceLevel);
        AltarMenu menu = (AltarMenu) altar.createMenu(9, player.getInventory(), player);
        if (lapis > 0) {
            menu.slots.get(AltarMenu.LAPIS_SLOT).set(new ItemStack(Items.LAPIS_LAZULI, lapis));
        }
        return menu;
    }

    private static boolean enchanted(GameTestHelper helper) {
        return !altar(helper).item().getEnchantments().isEmpty();
    }

    private static AltarBlockEntity altar(GameTestHelper helper) {
        return helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
    }

    private static void withPlayer(GameTestHelper helper, BiConsumer<GameTestHelper, ServerPlayer> body) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            body.accept(helper, player);
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }
}
