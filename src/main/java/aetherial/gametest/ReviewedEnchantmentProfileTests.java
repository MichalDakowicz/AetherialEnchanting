package aetherial.gametest;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.EnchantmentProfile;
import aetherial.AeColours;
import aetherial.tooltip.EnchantmentTint;
import aetherial.rune.AeRunes;

/** Checks reviewed category and carrier against the loaded registry and ordinary acquisition tags. */
public final class ReviewedEnchantmentProfileTests {
    private ReviewedEnchantmentProfileTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "reviewed_enchantment_categories_and_runes_match_registry",
            ReviewedEnchantmentProfileTests::profile);
        AeGameTest.register(event, "reviewed_names_and_book_tooltips_use_category_colors",
            ReviewedEnchantmentProfileTests::colors);
    }

    private static void colors(GameTestHelper helper) {
        for (var enchantment : helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .listElements().toList()) {
            if (!enchantment.unwrapKey().orElseThrow().identifier().getNamespace().equals("aetherial")) continue;
            int expected = enchantment.is(EnchantmentTags.CURSE) ? 0xFF5555
                : AeEnchantmentProfile.isAetherial(enchantment) ? AeColours.AETHERIAL : AeColours.VANILLA_GRAY;
            checkNameAndBook(helper, enchantment, 1, expected);
        }
        var sharpness = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SHARPNESS);
        checkNameAndBook(helper, sharpness, sharpness.value().getMaxLevel(), AeColours.VANILLA_GRAY);
        for (int depth : new int[] {1, 3}) {
            int level = sharpness.value().getMaxLevel() + depth;
            checkNameAndBook(helper, sharpness, level, AeColours.VANILLA_GRAY);
            var line = Enchantment.getFullname(sharpness, level);
            var numeral = line.getSiblings().getLast().getStyle().getColor();
            if (numeral == null || numeral.getValue() != EnchantmentTint.numeralColour(depth)) {
                helper.fail("over-cap numeral lost its separate danger tint");
            }
        }
        helper.succeed();
    }

    private static void checkNameAndBook(GameTestHelper helper, Holder<Enchantment> enchantment, int level,
                                         int expected) {
        var name = Enchantment.getFullname(enchantment, level);
        var color = name.getStyle().getColor();
        if (color == null || color.getValue() != expected) {
            helper.fail("lookup name color disagrees with reviewed category: " + enchantment);
        }
        ItemStack carrier = EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level));
        if (AeEnchantmentProfile.isRune(enchantment) ? !AeRunes.isPrepared(carrier) : !carrier.is(Items.ENCHANTED_BOOK)) {
            helper.fail("enchantment factory produced the wrong physical carrier: " + enchantment);
        }
        var line = carrier.getTooltipLines(Item.TooltipContext.of(helper.getLevel()), null, TooltipFlag.NORMAL).stream()
            .filter(component -> component.getString().equals(name.getString())).findFirst().orElseThrow();
        var bookColor = line.getStyle().getColor();
        if (bookColor == null || bookColor.getValue() != expected) {
            helper.fail("physical carrier tooltip lost the reviewed name color: " + enchantment);
        }
    }

    private static void profile(GameTestHelper helper) {
        Set<String> aetherial = new HashSet<>();
        Set<String> runes = new HashSet<>();
        int standard = 0;
        var access = helper.getLevel().registryAccess();
        for (var holder : helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .map(value -> (net.minecraft.core.Holder<Enchantment>) value).toList()) {
            String path = holder.unwrapKey().orElseThrow().identifier().getPath();
            if (holder.unwrapKey().orElseThrow().identifier().getNamespace().equals("aetherial")
                    && !AeEnchantmentProfile.isAetherial(holder)) {
                standard++;
                if (AeBacklash.canBacklash(access, holder, 255)) {
                    helper.fail("Standard mod enchantment gained backlash at a datapack level: " + path);
                }
            }
            if (AeEnchantmentProfile.isAetherial(holder)) aetherial.add(path);
            if (AeEnchantmentProfile.isRune(holder)) {
                runes.add(path);
                if (AeEnchantmentProfile.isOrdinaryAccess(holder)
                        || holder.is(EnchantmentTags.ON_RANDOM_LOOT)) {
                    helper.fail("rune appeared in an ordinary table or random loot path: " + path);
                }
            }
        }
        if (standard != 31 || !aetherial.equals(EnchantmentProfile.aetherialPaths())
                || !runes.equals(EnchantmentProfile.runePaths())) {
            helper.fail("loaded classification differs from the reviewed category and Rune roster");
        }
        var stasis = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.STASIS);
        var sharpness = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SHARPNESS);
        if (!AeBacklash.canBacklash(access, sharpness, sharpness.value().getMaxLevel() + 1)) {
            helper.fail("vanilla over-cap backlash regressed");
        }
        if (!new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(stasis)
                || !new ItemStack(Items.ELYTRA).supportsEnchantment(stasis)
                || new ItemStack(Items.DIAMOND_HELMET).supportsEnchantment(stasis)) {
            helper.fail("Stasis equipment support is not chestplate and elytra only");
        }
        helper.succeed();
    }
}
