package aetherial.enchant;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.tags.ItemTags;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Summons Channeling-style vanilla lightning after a successful direct sword or axe hit. */
public final class AeLightningStrike {
    // The attacker owns the timer, not a stack or item type. A weak key avoids retaining a player after it
    // leaves the level; changing weapons cannot create a second cooldown slot.
    private static final Map<Player, Long> LAST_STRIKE = new WeakHashMap<>();

    private AeLightningStrike() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeLightningStrike::onDamage);
    }

    private static void onDamage(LivingDamageEvent.Post event) {
        if (event.getHealthDamage() <= 0.0F || AeNativePowerHandler.isInsideOwnDamage()
                || AeFrostbite.isInsideOwnDamage() || AePilferHandler.isInsideSweep()
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        if (!event.getSource().is(DamageTypes.PLAYER_ATTACK)
                || !(event.getSource().getDirectEntity() instanceof Player player)
                || event.getSource().getEntity() != player) {
            return;
        }

        LivingEntity victim = event.getEntity();
        if (!AeInsight.isPrimaryHit(player, victim, event.getSource())) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!weapon.is(ItemTags.SWORDS) && !weapon.is(ItemTags.AXES)) {
            return;
        }
        int enchantmentLevel = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.LIGHTNING_STRIKE).map(weapon::getEnchantmentLevel).orElse(0);
        if (enchantmentLevel <= 0 || !level.isThundering() || !level.canSeeSky(victim.blockPosition())) {
            return;
        }

        long now = level.getGameTime();
        Long previous = LAST_STRIKE.get(player);
        if (previous != null && !LightningStrikeRules.ready(now, previous)) {
            return;
        }
        LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
        if (bolt == null) {
            return;
        }
        bolt.snapTo(victim.position());
        if (player instanceof ServerPlayer serverPlayer) {
            bolt.setCause(serverPlayer);
        }
        if (level.addFreshEntity(bolt)) {
            LAST_STRIKE.put(player, now);
        }
    }
}
