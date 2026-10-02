package aetherial.gametest;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.EnchantmentProfile;

/** Checks reviewed category and carrier against the loaded registry and ordinary acquisition tags. */
public final class ReviewedEnchantmentProfileTests {
    private ReviewedEnchantmentProfileTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "reviewed_enchantment_categories_and_runes_match_registry",
            ReviewedEnchantmentProfileTests::profile);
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
        if (standard != 17 || !aetherial.equals(EnchantmentProfile.aetherialPaths())
                || !runes.equals(EnchantmentProfile.runePaths())) {
            helper.fail("loaded classification differs from the reviewed 24/5 roster");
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
