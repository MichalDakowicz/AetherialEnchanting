package aetherial.enchant;

import java.util.UUID;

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
    private static final double ACCELERATION = 0.16;
    private static final double MAX_SPEED = 0.55;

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
                || entity.distanceToSqr(collector) > range * range || !canCollect(entity, collector)
                || !level.hasChunkAt(entity.blockPosition()) || !level.hasChunkAt(collector.blockPosition())) {
            return false;
        }
        Vec3 toward = collector.position().add(0.0, 0.35, 0.0).subtract(entity.position());
        double distance = toward.length();
        if (distance < 0.08) {
            return true;
        }
        double speed = Math.min(MAX_SPEED, Math.max(0.24,
            entity.getDeltaMovement().length() * 0.65 + ACCELERATION));
        Vec3 movement = toward.scale(speed / distance)
            .add(0.0, entity.getGravity(), 0.0);
        // Native Entity.move still resolves collision and pickup. We discard lateral momentum so the pull
        // actually points at the wearer, while its gravity correction keeps items moving to higher floors.
        if (movement.lengthSqr() > MAX_SPEED * MAX_SPEED) {
            movement = movement.normalize().scale(MAX_SPEED);
        }
        entity.setDeltaMovement(movement);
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
}
