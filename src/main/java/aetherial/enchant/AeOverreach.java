package aetherial.enchant;

import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class AeOverreach {
    private record Click(BlockPos pos, Direction face) {}
    private static final Map<Player, Click> CLICKS = new WeakHashMap<>();
    private AeOverreach() {}

    public static void register(IEventBus bus) {
        bus.addListener(EventPriority.LOWEST, AeOverreach::onClick);
    }

    private static void onClick(PlayerInteractEvent.LeftClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START && event.getFace() != null) {
            CLICKS.put(player, new Click(event.getPos().immutable(), event.getFace()));
        } else if (event.getAction() == PlayerInteractEvent.LeftClickBlock.Action.ABORT) {
            CLICKS.remove(player);
        }
    }

    public static void afterBreak(ServerPlayer player, BlockPos origin, boolean succeeded) {
        // Remove before entering vanilla destruction again. Neither the extra block nor a cancelled cut
        // can inherit this click, and delayed mining keeps the START face instead of guessing from gaze.
        Click click = CLICKS.remove(player);
        if (!succeeded || click == null || !click.pos().equals(origin)) return;
        var level = player.level();
        var stack = player.getMainHandItem();
        if (!(stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS))
                || AeEnchantmentLevels.of(level, stack, AeEnchantments.OVERREACH) <= 0
                || !AeCurseDice.triggers(level)) return;
        BlockPos behind = origin.relative(click.face().getOpposite());
        if (!level.isLoaded(behind) || !level.getWorldBorder().isWithinBounds(behind)
                || !player.mayInteract(level, behind)
                || player.blockActionRestricted(level, behind, player.gameMode.getGameModeForPlayer())) return;
        var state = level.getBlockState(behind);
        if (state.isAir() || state.getDestroySpeed(level, behind) < 0.0F) return;
        // The real game mode posts protection events and applies normal drops, stats and tool wear.
        // Vein mining's helper omits the break event, which would silently bypass third-party claims here.
        player.gameMode.destroyBlock(behind);
    }
}
