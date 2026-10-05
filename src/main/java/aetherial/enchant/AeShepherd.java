package aetherial.enchant;

import java.util.Comparator;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.IShearable;

public final class AeShepherd {
    private AeShepherd() {}

    public static int level(Player player, ItemStack shears, LivingEntity target) {
        if (!(target instanceof Sheep sheep) || !sheep.readyForShearing()) {
            return 0;
        }
        var enchantment = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.SHEPHERD);
        return enchantment.map(shears::getEnchantmentLevel).orElse(0);
    }

    public static boolean backlash(Player player, ItemStack shears, ServerLevel level) {
        AeBacklashRoll.Outcome outcome = AeBacklashRoll.roll(
            level.registryAccess(), shears, BacklashAction.SHEAR, AeBacklashDice.of(level));
        if (!outcome.fizzles()) {
            return false;
        }
        for (AeBacklashRoll.Firing firing : outcome.firings()) {
            BacklashEffects.apply(level, player, firing, shears, null);
        }
        return true;
    }

    public static void afterPrimary(Player player, ItemStack shears, Sheep primary, InteractionHand hand,
                                    ServerLevel level, int enchantmentLevel) {
        bonusWool(primary, level, enchantmentLevel);

        double radius = AeShepherdRules.nearbyRadius(enchantmentLevel);
        if (radius <= 0.0) {
            return;
        }

        // The original call has already charged the first wear. Nearest sheep go first so a nearly broken
        // pair of shears has a stable, visible outcome and can never shear a neighbor without paying its wear.
        var nearby = level.getEntitiesOfClass(Sheep.class, primary.getBoundingBox().inflate(radius),
            sheep -> sheep != primary && AeShepherdRules.inReach(enchantmentLevel,
                sheep.distanceToSqr(primary)));
        nearby.sort(Comparator.comparingDouble(primary::distanceToSqr));
        for (Sheep sheep : nearby) {
            if (shears.isEmpty()) {
                break;
            }
            IShearable shearable = sheep;
            if (!shearable.isShearable(player, shears, level, sheep.blockPosition())) {
                continue;
            }
            var drops = shearable.onSheared(player, shears, level, sheep.blockPosition());
            for (ItemStack drop : drops) {
                shearable.spawnShearedDrop(level, sheep.blockPosition(), drop);
            }
            bonusWool(sheep, level, enchantmentLevel);
            sheep.gameEvent(GameEvent.SHEAR, player);
            shears.hurtAndBreak(1, player, hand.asEquipmentSlot());
        }
    }

    private static void bonusWool(Sheep sheep, ServerLevel level, int enchantmentLevel) {
        if (AeShepherdRules.bonusWool(enchantmentLevel, AeShepherdDice.of(level).getAsDouble())) {
            ((IShearable) sheep).spawnShearedDrop(level, sheep.blockPosition(),
                new ItemStack(Blocks.WOOL.pick(sheep.getColor())));
        }
    }
}
