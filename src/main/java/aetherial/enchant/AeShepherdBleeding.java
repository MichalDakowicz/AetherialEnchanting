package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import aetherial.AetherialEnchanting;

/** Applies each Shepherd self-cut as four server-side damage pulses across ten seconds. */
public final class AeShepherdBleeding {
    public static final ResourceKey<DamageType> DAMAGE = ResourceKey.create(
        Registries.DAMAGE_TYPE, AetherialEnchanting.id("shepherd_bleed"));

    // A weak key lets a disconnected player or dead player instance go without retaining a server world.
    // Multiple cuts stay independent, so another unlucky use cannot erase damage still owed by the first.
    private static final Map<Player, List<Bleed>> ACTIVE = new WeakHashMap<>();

    private AeShepherdBleeding() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeShepherdBleeding::onPlayerTick);
    }

    public static void start(Player player, ServerLevel level) {
        ACTIVE.computeIfAbsent(player, ignored -> new ArrayList<>())
            .add(new Bleed(level.getGameTime() + AeShepherdRules.BLEED_INTERVAL_TICKS,
                AeShepherdRules.BLEED_PULSES));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level() instanceof ServerLevel level) {
            tick(player, level, level.getGameTime());
        }
    }

    /** The event's actual clock, exposed so a gametest can advance the same state without waiting ten seconds. */
    public static void tick(Player player, ServerLevel level, long now) {
        List<Bleed> bleeds = ACTIVE.get(player);
        if (bleeds == null) {
            return;
        }
        if (!player.isAlive()) {
            ACTIVE.remove(player);
            return;
        }

        for (int index = 0; index < bleeds.size();) {
            Bleed bleed = bleeds.get(index);
            if (now >= bleed.nextPulse) {
                // The damage type is tagged to bypass armor, enchantments and hit cooldown. A raw health
                // subtraction would also bypass those, but would hide the cause from damage hooks and death.
                player.hurtServer(level, player.damageSources().source(DAMAGE),
                    AeShepherdRules.BLEED_DAMAGE_PER_PULSE);
                bleed.remaining--;
                bleed.nextPulse += AeShepherdRules.BLEED_INTERVAL_TICKS;
            }
            if (bleed.remaining == 0) {
                bleeds.remove(index);
            } else {
                index++;
            }
        }
        if (bleeds.isEmpty()) {
            ACTIVE.remove(player);
        }
    }

    private static final class Bleed {
        private long nextPulse;
        private int remaining;

        private Bleed(long nextPulse, int remaining) {
            this.nextPulse = nextPulse;
            this.remaining = remaining;
        }
    }
}
