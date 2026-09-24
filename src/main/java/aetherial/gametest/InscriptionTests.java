package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.GameType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.enchant.InscriptionCost;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;
import aetherial.menu.AltarMenu;

/** Real-world checks for the item, offerings and currency transaction. */
public final class InscriptionTests {
    private static final BlockPos ALTAR = new BlockPos(5, 1, 5);
    private static final BlockPos[] PEDESTALS = {
        ALTAR.offset(2, 0, 0), ALTAR.offset(-2, 0, 0),
        ALTAR.offset(0, 0, 2), ALTAR.offset(0, 0, -2)
    };

    private InscriptionTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "inscription_writes_exact_level_on_a_book", InscriptionTests::book);
        AeGameTest.register(event, "inscription_uses_reagents_and_charges_both_currencies", InscriptionTests::charges);
        AeGameTest.register(event, "inscription_refusal_leaves_everything_in_place", InscriptionTests::refusal);
        AeGameTest.register(event, "inscription_raises_over_cap_one_step", InscriptionTests::overCap);
        AeGameTest.register(event, "altar_keeps_the_worked_item_after_closing", InscriptionTests::keepsItem);
        AeGameTest.register(event, "pardoned_enchantments_need_a_pedestal_convergence",
            InscriptionTests::pardonedPair);
        AeGameTest.register(event, "unpardoned_enchantments_stay_incompatible",
            InscriptionTests::unpardonedPair);
        AeGameTest.register(event, "declared_widening_places_protection_on_elytra",
            InscriptionTests::widenedPlacement);
        AeGameTest.register(event, "undeclared_widening_stays_unsupported",
            InscriptionTests::unwidenedPlacement);
        AeGameTest.register(event, "inscription_heals_an_item_the_old_extraction_marked",
            InscriptionTests::healsMarkedItem);
    }

    private static void book(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> sharpness = sharpness(helper);
        InscriptionCost.Price cost = AeInscription.price(new ItemStack(Items.BOOK), sharpness, 3,
            AeInscription.Source.CRAFT);
        offerings(helper, cost);
        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            new TestPurse(1_000_000, 1_000_000), new ItemStack(Items.BOOK), sharpness, 3,
            AeInscription.Source.CRAFT);
        if (!result.succeeded() || !result.output().is(Items.ENCHANTED_BOOK)
                || EnchantmentHelper.getEnchantmentsForCrafting(result.output()).getLevel(sharpness) != 3) {
            helper.fail(Component.literal("book inscription did not yield Sharpness III: " + result.verdict()));
        }
        helper.succeed();
    }

    private static void charges(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        InscriptionCost.Price cost = AeInscription.price(sword, sharpness, 3, AeInscription.Source.CRAFT);
        offerings(helper, cost);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);
        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            purse, sword, sharpness, 3, AeInscription.Source.CRAFT);
        if (!result.succeeded() || result.output().getEnchantments().getLevel(sharpness) != 3) {
            helper.fail(Component.literal("sword inscription failed: " + result.verdict()));
        }
        if (purse.essenceSpent() != cost.essence() || purse.experienceSpent() != cost.experience()) {
            helper.fail(Component.literal("inscription did not charge its displayed price"));
        }
        if (AeInscription.offerings(helper.getLevel(), altar).covers(cost.ingredients())) {
            helper.fail(Component.literal("inscription left all its reagents on the pedestals"));
        }
        helper.succeed();
    }

    private static void refusal(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            purse, sword, sharpness(helper), 3, AeInscription.Source.CRAFT);
        if (result.verdict() != AeInscription.Verdict.NEEDS_INGREDIENTS || !purse.spentNothing()
                || !sword.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("refused inscription changed the sword or took currency: "
                + result.verdict()));
        }
        helper.succeed();
    }

    private static void overCap(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, true);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, sharpness.value().getMaxLevel());
        int next = sharpness.value().getMaxLevel() + 1;
        InscriptionCost.Price cost = AeInscription.price(sword, sharpness, next, AeInscription.Source.CRAFT);
        offerings(helper, cost);
        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            new TestPurse(1_000_000, 1_000_000), sword, sharpness, next, AeInscription.Source.CRAFT);
        if (!result.succeeded() || result.output().getEnchantments().getLevel(sharpness) != next) {
            helper.fail(Component.literal("one-step over-cap inscription failed: " + result.verdict()));
        }
        helper.succeed();
    }

    private static void keepsItem(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        AltarMenu first = (AltarMenu) altar.createMenu(1, player.getInventory(), player);
        if (first == null || !first.input().is(Items.DIAMOND_SWORD)) {
            helper.fail(Component.literal("the stored sword was not in the altar menu"));
        }
        first.removed(player);
        AltarMenu second = (AltarMenu) altar.createMenu(2, player.getInventory(), player);
        if (second == null || !second.input().is(Items.DIAMOND_SWORD)
                || !altar.item().is(Items.DIAMOND_SWORD)) {
            helper.fail(Component.literal("closing the menu emptied the altar"));
        }
        helper.succeed();
    }

    private static void pardonedPair(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false, 3);
        Holder<Enchantment> infinity = enchantment(helper, Enchantments.INFINITY);
        Holder<Enchantment> mending = enchantment(helper, Enchantments.MENDING);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(mending, 1);
        InscriptionCost.Price cost = AeInscription.price(bow, infinity, 1, AeInscription.Source.CRAFT);
        offerings(helper, cost);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);

        AeInscription.Result withoutConvergence = AeInscription.perform(helper.getLevel(), altar,
            purse, bow, infinity, 1, AeInscription.Source.CRAFT);
        if (withoutConvergence.verdict() != AeInscription.Verdict.NEEDS_CONVERGENCE
                || !purse.spentNothing() || bow.getEnchantments().getLevel(infinity) != 0) {
            helper.fail(Component.literal("pardoned pair bypassed the four-pedestal convergence: "
                + withoutConvergence.verdict()));
        }

        helper.setBlock(PEDESTALS[3], AeBlocks.PEDESTAL.get());
        altar.invalidateSurvey();
        AeInscription.Result withConvergence = AeInscription.perform(helper.getLevel(), altar,
            purse, bow, infinity, 1, AeInscription.Source.CRAFT);
        if (!withConvergence.succeeded()
                || withConvergence.output().getEnchantments().getLevel(infinity) != 1
                || withConvergence.output().getEnchantments().getLevel(mending) != 1) {
            helper.fail(Component.literal("convergence did not permit Infinity beside Mending: "
                + withConvergence.verdict()));
        }
        helper.succeed();
    }

    private static void unpardonedPair(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> fortune = enchantment(helper, Enchantments.FORTUNE);
        Holder<Enchantment> silkTouch = enchantment(helper, Enchantments.SILK_TOUCH);
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        pickaxe.enchant(silkTouch, 1);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);

        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            purse, pickaxe, fortune, 1, AeInscription.Source.CRAFT);
        if (result.verdict() != AeInscription.Verdict.INCOMPATIBLE
                || !purse.spentNothing() || pickaxe.getEnchantments().getLevel(fortune) != 0) {
            helper.fail(Component.literal("Fortune was allowed beside Silk Touch: " + result.verdict()));
        }
        helper.succeed();
    }

    private static void widenedPlacement(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> protection = enchantment(helper, Enchantments.PROTECTION);
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        InscriptionCost.Price cost = AeInscription.price(elytra, protection, 1, AeInscription.Source.CRAFT);
        offerings(helper, cost);

        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            new TestPurse(1_000_000, 1_000_000), elytra, protection, 1, AeInscription.Source.CRAFT);
        if (!result.succeeded() || result.output().getEnchantments().getLevel(protection) != 1) {
            helper.fail(Component.literal("declared widening did not place Protection on an elytra: "
                + result.verdict()));
        }
        helper.succeed();
    }

    private static void unwidenedPlacement(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> featherFalling = enchantment(helper, Enchantments.FEATHER_FALLING);
        ItemStack elytra = new ItemStack(Items.ELYTRA);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);

        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            purse, elytra, featherFalling, 1, AeInscription.Source.CRAFT);
        if (result.verdict() != AeInscription.Verdict.NOT_SUPPORTED
                || !purse.spentNothing() || elytra.getEnchantments().getLevel(featherFalling) != 0) {
            helper.fail(Component.literal("undeclared elytra widening was accepted: " + result.verdict()));
        }
        helper.succeed();
    }

    /**
     * An item stripped by the extraction that used to remove the enchantment component outright. It carries a
     * removal marker, so {@code canStoreEnchantments} says no; the altar must still take it, and writing the
     * glyph clears the marker. Items already in players' worlds are in this state.
     */
    private static void healsMarkedItem(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, false);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.remove(net.minecraft.core.component.DataComponents.ENCHANTMENTS);
        if (EnchantmentHelper.canStoreEnchantments(sword)) {
            helper.fail(Component.literal("the fixture did not reproduce the marker"));
        }
        InscriptionCost.Price cost = AeInscription.price(sword, sharpness, 3, AeInscription.Source.CRAFT);
        offerings(helper, cost);
        AeInscription.Result result = AeInscription.perform(helper.getLevel(), altar,
            new TestPurse(1_000_000, 1_000_000), sword, sharpness, 3, AeInscription.Source.CRAFT);
        if (!result.succeeded() || result.output().getEnchantments().getLevel(sharpness) != 3) {
            helper.fail(Component.literal("a marked sword was refused: " + result.verdict()));
        }
        if (!EnchantmentHelper.canStoreEnchantments(result.output())) {
            helper.fail(Component.literal("inscribing the marked sword did not clear the marker"));
        }
        helper.succeed();
    }

    private static AltarBlockEntity room(GameTestHelper helper, boolean brazier) {
        return room(helper, brazier, PEDESTALS.length);
    }

    private static AltarBlockEntity room(GameTestHelper helper, boolean brazier, int pedestalCount) {
        BlockPos at = ALTAR;
        helper.setBlock(at, AeBlocks.ALTAR.get());
        for (int i = 0; i < pedestalCount; i++) {
            helper.setBlock(PEDESTALS[i], AeBlocks.PEDESTAL.get());
        }
        if (brazier) helper.setBlock(at.offset(2, 0, 2), AeBlocks.BRAZIER.get());
        return helper.getBlockEntity(at, AltarBlockEntity.class);
    }

    private static void offerings(GameTestHelper helper, InscriptionCost.Price price) {
        int[] counts = {price.ingredients().lapis(), price.ingredients().amethyst(),
            price.ingredients().diamonds(), price.ingredients().tomes()};
        var items = new net.minecraft.world.item.Item[] {Items.LAPIS_LAZULI, Items.AMETHYST_SHARD,
            Items.DIAMOND, AeItems.AETHERIAL_TOME.get()};
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > 0) {
                helper.getBlockEntity(PEDESTALS[i], PedestalBlockEntity.class)
                    .setOffering(new ItemStack(items[i], counts[i]));
            }
        }
    }

    private static Holder<Enchantment> sharpness(GameTestHelper helper) {
        return enchantment(helper, Enchantments.SHARPNESS);
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper,
                                                    net.minecraft.resources.ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(key);
    }
}
