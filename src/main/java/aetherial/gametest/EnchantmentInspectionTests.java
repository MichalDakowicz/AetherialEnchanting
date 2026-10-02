package aetherial.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeEnchantmentInspection;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.BacklashAction;
import aetherial.integrity.AeIntegrity;
import aetherial.rune.AeRunes;

/** The lookup's promises are checked against the real synced registry and the gameplay display path. */
public final class EnchantmentInspectionTests {
    private EnchantmentInspectionTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "lookup_filters_items_and_stored_books", EnchantmentInspectionTests::filters);
        AeGameTest.register(event, "lookup_respects_both_backlash_gates", EnchantmentInspectionTests::gates);
        AeGameTest.register(event, "lookup_uses_context_without_mutating_it", EnchantmentInspectionTests::context);
        AeGameTest.register(event, "lookup_books_are_reference_not_active", EnchantmentInspectionTests::books);
        AeGameTest.register(event, "lookup_runes_show_reference_odds_but_remain_inert",
            EnchantmentInspectionTests::runes);
    }

    private static void filters(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var sharpness = holder(helper, Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, 5);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(sharpness, 7);
        check(helper, AeEnchantmentInspection.entries(access, sword, true).equals(java.util.List.of(sharpness)),
            "item filter included something not on the sword");
        check(helper, AeEnchantmentInspection.entries(access, book, true).equals(java.util.List.of(sharpness)),
            "stored enchantments were omitted");
        check(helper, AeEnchantmentInspection.entries(access, new ItemStack(Items.STICK), true).isEmpty(),
            "an unenchanted hovered item must produce empty results, not the catalogue");
        check(helper, AeEnchantmentInspection.entries(access, ItemStack.EMPTY, false).size()
            == access.lookupOrThrow(Registries.ENCHANTMENT).size(), "full catalogue omitted registry entries");
        helper.succeed();
    }

    private static void gates(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var sharpness = holder(helper, Enchantments.SHARPNESS);
        check(helper, AeEnchantmentInspection.chance(access, sharpness, 5, ItemStack.EMPTY) == 0,
            "normal Sharpness was marked dangerous");
        check(helper, AeEnchantmentInspection.chance(access, sharpness, 6, ItemStack.EMPTY) > 0,
            "over-cap Sharpness was marked safe");
        check(helper, AeEnchantmentInspection.chance(access, holder(helper, AeEnchantments.SIPHON), 1, ItemStack.EMPTY) > 0,
            "base-level Siphon was marked safe");
        check(helper, AeEnchantmentInspection.chance(access, holder(helper, Enchantments.MENDING), 10, ItemStack.EMPTY) == 0,
            "a missing consequence row was treated as a real backlash");
        helper.succeed();
    }

    private static void context(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var sharpness = holder(helper, Enchantments.SHARPNESS);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(sharpness, 7);
        sword.enchant(holder(helper, AeEnchantments.GROUNDING), 2);
        AeIntegrity.ensurePool(sword, 40);
        AeIntegrity.spend(sword, 40);
        double expected = AeBacklashRoll.chanceFor(access, sword, BacklashAction.MELEE_ATTACK);
        // A neighbour must affect the whole-item display, but never this enchantment's own odds.
        sword.enchant(holder(helper, AeEnchantments.SIPHON), 1);
        ItemStack before = sword.copy();
        check(helper, Math.abs(AeEnchantmentInspection.chance(access, sharpness, 7, sword) - expected) < 1e-10,
            "preview lost depletion or Grounding, or included a neighbouring enchantment");
        AeEnchantmentInspection.chance(access, sharpness, 6, sword);
        check(helper, ItemStack.isSameItemSameComponents(before, sword), "inspection changed the source item");
        ItemStack fresh = new ItemStack(Items.DIAMOND_SWORD);
        fresh.enchant(sharpness, 7);
        AeEnchantmentInspection.chance(access, sharpness, 7, fresh);
        check(helper, !AeIntegrity.hasPool(fresh), "a read-only preview granted a pool");
        helper.succeed();
    }

    private static void books(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var sharpness = holder(helper, Enchantments.SHARPNESS);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(sharpness, 7);
        book.enchant(holder(helper, AeEnchantments.GROUNDING), 3);
        AeIntegrity.ensurePool(book, 40);
        AeIntegrity.spend(book, 40);
        double reference = AeEnchantmentInspection.chance(access, sharpness, 7, ItemStack.EMPTY);
        check(helper, reference > 0 && AeEnchantmentInspection.chance(access, sharpness, 7, book) == reference,
            "a book's stored Grounding or integrity contaminated the applied-enchantment reference");
        check(helper, AeBacklashRoll.chanceFor(access, book, BacklashAction.MELEE_ATTACK) == 0,
            "the book itself was marked dangerous");
        helper.succeed();
    }

    private static void runes(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var stasis = holder(helper, AeEnchantments.STASIS);
        ItemStack rune = AeRunes.create(stasis, 1);
        check(helper, AeRunes.isPrepared(rune), "test did not make a prepared Stasis rune");
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(stasis, 1);
        AeIntegrity.ensurePool(rune, 40);
        AeIntegrity.spend(rune, 40);
        ItemStack before = rune.copy();

        double reference = AeEnchantmentInspection.chance(access, stasis, 1, ItemStack.EMPTY);
        check(helper, reference > 0.0, "Stasis reference odds are missing");
        check(helper, AeEnchantmentInspection.chance(access, stasis, 1, rune) == reference
                && AeEnchantmentInspection.chance(access, stasis, 1, book) == reference,
            "rune or book cargo changed Stasis reference odds");
        check(helper, AeBacklashRoll.chanceFor(access, rune, BacklashAction.INCOMING_DAMAGE) == 0.0,
            "prepared rune itself was given active backlash odds");
        check(helper, !AeBacklashRoll.roll(access, rune, BacklashAction.INCOMING_DAMAGE, () -> 0.0).fizzles(),
            "forced backlash fired on prepared rune cargo");
        check(helper, ItemStack.isSameItemSameComponents(before, rune),
            "inspection or forced roll changed the prepared rune");
        helper.succeed();
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(Component.literal(message));
        }
    }
}
