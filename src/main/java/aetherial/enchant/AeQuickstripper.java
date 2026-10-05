package aetherial.enchant;

import com.google.common.collect.MapMaker;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;

/** Keeps the pending hold scoped to its player, hand, axe stack, starting point, and aimed log. */
public final class AeQuickstripper {
    public static final int HOLD_TICKS = 20;
    public static final int MAX_LOGS = 16;
    public static final int USE_DURATION = 72000;

    // Entity equality uses numeric ID, shared by the integrated server player and its client mirror.
    // WeakHashMap merged those different stacks into one hold; the other side's tick then canceled it.
    // Weak identity keys isolate both logical sides while still releasing unloaded/disconnected players.
    private static final Map<Player, Pending> PENDING = new MapMaker().weakKeys().makeMap();
    private static final ThreadLocal<Boolean> BATCHING = ThreadLocal.withInitial(() -> false);

    private record Pending(BlockPos root, BlockState strippedRoot, String family, Vec3 playerPosition,
                           InteractionHand hand, ItemStack stack, Direction face) {}

    private AeQuickstripper() {}

    public static boolean isBatching() {
        return BATCHING.get();
    }

    public static int level(Level world, ItemStack axe) {
        return AeEnchantmentLevels.of(world, axe, AeEnchantments.QUICKSTRIPPER);
    }

    public static boolean isEnchantedAxe(LivingEntity user, ItemStack stack) {
        return stack.getItem() instanceof AxeItem && level(user.level(), stack) > 0;
    }

    public static void begin(UseOnContext context, BlockState original, BlockState stripped) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player == null || isBatching() || !isEnchantedAxe(player, stack) || !original.is(BlockTags.LOGS)) return;
        BlockState expected = original.getToolModifiedState(context, ItemAbilities.AXE_STRIP, false);
        if (expected == null || !expected.equals(stripped)) return;

        String family = family(original);
        if (family == null) return;
        PENDING.put(player, new Pending(context.getClickedPos().immutable(), stripped, family,
            player.position(), context.getHand(), stack, context.getClickedFace()));
        // Starting use after vanilla's first strip keeps a quick tap unchanged. The item duration is
        // extended only for an enchanted axe; no custom key or packet is needed for the hold gesture.
        player.startUsingItem(context.getHand());
    }

    public static void tick(Level world, LivingEntity user, ItemStack axe, int ticksRemaining) {
        if (!(user instanceof Player player)) return;
        Pending pending = PENDING.get(player);
        if (pending == null) return;
        if (!player.isUsingItem() || player.getUsedItemHand() != pending.hand || pending.stack != axe
                || player.getItemInHand(pending.hand) != axe || axe.isEmpty()
                || !world.getBlockState(pending.root).equals(pending.strippedRoot)
                || player.position().distanceToSqr(pending.playerPosition) > 0.01) {
            PENDING.remove(player);
            return;
        }
        int elapsed = USE_DURATION - ticksRemaining + 1;
        if (elapsed > 2) {
            // LivingEntity.getViewYRot(1) reads head yaw, which the server's movement packet does not
            // update with the camera yaw. A normal server player can therefore keep looking at the log
            // while Player.pick traces from stale head yaw and cancels the hold. Trace from the packet-driven
            // body yaw and pitch instead, after the same two-tick rotation grace.
            Vec3 from = player.getEyePosition();
            Vec3 to = from.add(player.getLookAngle().scale(player.blockInteractionRange()));
            HitResult hit = world.clip(new ClipContext(from, to, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, player));
            if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(pending.root)) {
                PENDING.remove(player);
                return;
            }
        }
        if (elapsed < HOLD_TICKS) return;
        PENDING.remove(player); // Reentrant axe uses in the batch must never create another pending hold.
        if (!world.isClientSide()) stripConnected(world, player, axe, pending);
    }

    private static void stripConnected(Level world, Player player, ItemStack axe, Pending pending) {
        QuickstripperCluster.Node root = node(pending.root);
        // The root was already stripped on click, so it is inserted unconditionally by select;
        // only still-unstripped neighboring logs need to satisfy the original wood family.
        var connected = QuickstripperCluster.select(root, MAX_LOGS, n ->
            pending.family.equals(family(world.getBlockState(pos(n)))));
        BATCHING.set(true);
        try {
            for (int i = 1; i < connected.size() && !axe.isEmpty(); i++) {
                BlockPos position = pos(connected.get(i));
                if (!pending.family.equals(family(world.getBlockState(position)))) continue;
                // Route each extra log through the axe's ordinary interaction. It owns durability,
                // stripping data maps, permissions, events, and mod compatibility; a raw setBlock bypasses them.
                BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(position), pending.face, position, false);
                axe.useOn(new UseOnContext(world, player, pending.hand, axe, hit));
            }
        } finally {
            BATCHING.remove();
        }
    }

    private static String family(BlockState state) {
        if (!state.is(BlockTags.LOGS) || AxeItem.getAxeStrippingState(state) == null) return null;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        String name = id.getPath();
        for (String suffix : new String[]{"_log", "_wood", "_stem", "_hyphae"}) {
            if (name.endsWith(suffix)) {
                return id.getNamespace() + ':' + name.substring(0, name.length() - suffix.length());
            }
        }
        return id.toString();
    }

    private static QuickstripperCluster.Node node(BlockPos pos) {
        return new QuickstripperCluster.Node(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos pos(QuickstripperCluster.Node node) {
        return new BlockPos(node.x(), node.y(), node.z());
    }
}
