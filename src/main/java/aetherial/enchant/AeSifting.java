package aetherial.enchant;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/** Adds one independent bonus to a completed player shovel harvest without changing the block's own loot. */
public final class AeSifting {
    private static final Dice WORLD_DICE = new Dice() {
        @Override public double chance(ServerLevel level) { return level.getRandom().nextDouble(); }
        @Override public int pick(ServerLevel level, int bound) { return level.getRandom().nextInt(bound); }
    };
    private static volatile Dice dice = WORLD_DICE;

    public interface Dice {
        double chance(ServerLevel level);
        int pick(ServerLevel level, int bound);
    }

    private AeSifting() {}

    public static Dice holdingDice() {
        return dice;
    }

    public static void holdDice(Dice replacement) {
        dice = Objects.requireNonNull(replacement);
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeSifting::onBlockDrops);
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        if (event.isCanceled() || !(event.getBreaker() instanceof Player player)
                || player.preventsBlockDrops() || !event.getLevel().getGameRules().get(GameRules.BLOCK_DROPS)
                || !event.getTool().is(ItemTags.SHOVELS)
                || !(event.getState().is(Blocks.DIRT) || event.getState().is(Blocks.SAND)
                    || event.getState().is(Blocks.GRAVEL))) return;

        ServerLevel level = event.getLevel();
        int enchantmentLevel = AeEnchantmentLevels.of(level, event.getTool(), AeEnchantments.SIFTING);
        if (enchantmentLevel <= 0) return;

        Dice currentDice = dice;
        double chanceRoll = currentDice.chance(level);
        if (chanceRoll >= SiftingRules.chance(enchantmentLevel)) return;
        SiftingRules.Bonus bonus = SiftingRules.bonus(enchantmentLevel, chanceRoll,
            currentDice.pick(level, SiftingRules.poolSize(enchantmentLevel)));
        if (bonus == null) return;

        BlockPos pos = event.getPos();
        ItemEntity extra = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5,
            pos.getZ() + 0.5, new ItemStack(item(bonus)));
        extra.setDefaultPickUpDelay();
        // BlockDropsEvent spawns this list after listeners finish; adding one entity preserves the
        // original Silk Touch/Fortune loot and keeps the bonus under the event's cancellation rules.
        event.getDrops().add(extra);
    }

    private static Item item(SiftingRules.Bonus bonus) {
        return switch (bonus) {
            case CLAY_BALL -> Items.CLAY_BALL;
            case FLINT -> Items.FLINT;
            case BONE -> Items.BONE;
            case BONE_MEAL -> Items.BONE_MEAL;
            case COPPER_NUGGET -> Items.COPPER_NUGGET;
            case IRON_NUGGET -> Items.IRON_NUGGET;
            case GOLD_NUGGET -> Items.GOLD_NUGGET;
        };
    }
}
