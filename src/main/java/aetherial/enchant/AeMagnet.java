package aetherial.enchant;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import aetherial.essence.EssenceOrb;
import aetherial.registry.AeAttachments;

/** Server-authoritative Magnet attraction; the client only requests a toggle. */
public final class AeMagnet {
    private static final Map<Entity, Route> ROUTES = new WeakHashMap<>();
    private static final int ROUTE_TICKS = 20;

    private AeMagnet() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeMagnet::onTick);
    }

    private static void onTick(EntityTickEvent.Post event) {
        if (event.getEntity().level() instanceof ServerLevel level) {
            attract(level, event.getEntity());
        }
    }

    /** Called by the serverbound key payload. No client-provided state is trusted. */
    public static void toggle(ServerPlayer player) {
        if (level(player) > 0) {
            player.setData(AeAttachments.MAGNET_ENABLED, !player.getData(AeAttachments.MAGNET_ENABLED));
            if (player.connection != null) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable(
                    player.getData(AeAttachments.MAGNET_ENABLED) ? "message.aetherial.magnet.on"
                        : "message.aetherial.magnet.off"), true);
            }
        }
    }

    /** One actual entity tick's pull. Exposed to gametests with mock players. */
    public static void attract(ServerLevel level, Entity entity) {
        if (!(entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof EssenceOrb)
                || !entity.isAlive()) {
            return;
        }
        ServerPlayer collector = null;
        double nearest = Double.MAX_VALUE;
        for (ServerPlayer player : level.players()) {
            int enchantLevel = level(player);
            int range = range(enchantLevel);
            double distance = entity.distanceToSqr(player);
            if (range == 0 || !player.getData(AeAttachments.MAGNET_ENABLED)
                    || player.isSpectator() || !player.isAlive() || distance > range * range
                    || distance >= nearest || !canCollect(entity, player)) {
                continue;
            }
            collector = player;
            nearest = distance;
        }
        if (collector == null) {
            ROUTES.remove(entity);
            return;
        }

        attractTo(level, entity, collector);
    }

    /** Applies one server tick of attraction for a specific wearer; mock-player tests use this entry point. */
    public static boolean attractTo(ServerLevel level, Entity entity, ServerPlayer collector) {
        int range = range(level(collector));
        if (!(entity instanceof ItemEntity || entity instanceof ExperienceOrb || entity instanceof EssenceOrb)
                || !entity.isAlive() || range == 0 || !collector.getData(AeAttachments.MAGNET_ENABLED)
                || collector.isSpectator() || !collector.isAlive()
                || entity.distanceToSqr(collector) > range * range || !canCollect(entity, collector)) {
            return false;
        }
        BlockPos goal = collector.blockPosition();
        Route route = ROUTES.get(entity);
        if (route == null || !route.collector().equals(collector.getUUID())
                || !route.goal().equals(goal) || level.getGameTime() >= route.expiresAt()) {
            route = new Route(collector.getUUID(), goal,
                MagnetPath.route(level, entity, collector.position(), range), 1, level.getGameTime() + ROUTE_TICKS);
            ROUTES.put(entity, route);
        }
        List<BlockPos> steps = route.steps();
        if (steps.isEmpty()) {
            return false;
        }
        int index = route.index();
        while (index < steps.size() && entity.position().distanceToSqr(MagnetPath.waypoint(steps.get(index))) < 0.12) {
            index++;
        }
        ROUTES.put(entity, new Route(route.collector(), goal, steps, index, route.expiresAt()));
        Vec3 target = index < steps.size()
            ? MagnetPath.waypoint(steps.get(index))
            : collector.position().add(0.0, 0.35, 0.0);
        Vec3 toward = target.subtract(entity.position());
        double distance = toward.length();
        if (distance < 0.08) {
            return true;
        }
        Vec3 movement = entity.getDeltaMovement();
        double acceleration = 0.075;
        double maxSpeed = 0.32;
        double x = Math.clamp(movement.x * 0.75 + toward.x / distance * acceleration, -maxSpeed, maxSpeed);
        double y = Math.clamp(movement.y * 0.75 + toward.y / distance * acceleration + entity.getGravity(),
            -maxSpeed, maxSpeed);
        double z = Math.clamp(movement.z * 0.75 + toward.z / distance * acceleration, -maxSpeed, maxSpeed);
        // Native Entity.move on the next tick resolves the actual block collision. We never move the entity
        // directly, change noPhysics, or call playerTouch; normal pickup hooks and throttles remain in force.
        entity.setDeltaMovement(x, y, z);
        return true;
    }

    public static int range(int level) {
        return switch (level) {
            case 1 -> 8;
            case 2 -> 12;
            case 3 -> 16;
            default -> 0;
        };
    }

    private static int level(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 0;
        }
        return AeEnchantmentLevels.of(level, player.getItemBySlot(EquipmentSlot.LEGS),
            AeEnchantments.MAGNET);
    }

    private static boolean canCollect(Entity entity, ServerPlayer player) {
        if (entity instanceof ItemEntity item) {
            UUID target = item.getTarget();
            return !item.hasPickUpDelay() && (target == null || target.equals(player.getUUID()));
        }
        return true;
    }

    private record Route(UUID collector, BlockPos goal, List<BlockPos> steps, int index, long expiresAt) {}
}
