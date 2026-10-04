package aetherial.enchant;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/** Pilfer rolls an extra loot-table stack without invoking the mob's death or equipment-drop routines. */
public final class AePilferHandler {
    // Post runs after die(), which clears Mob's custom loot-table override. Capture the table before that
    // happens, but wait for Post's final health damage before rolling anything. A deque preserves an outer
    // hit if another damage listener nests a hit on the same mob; weak keys cannot keep removed mobs alive.
    private static final Map<LivingEntity, Deque<PendingHit>> PENDING = new WeakHashMap<>();
    private static boolean insideLoot;
    private static boolean insideSweep;

    private AePilferHandler() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AePilferHandler::beforeDamage);
        gameBus.addListener(AePilferHandler::afterDamage);
    }

    /** Scoped by the sweep damage call, because vanilla reuses the primary hit's damage source. */
    public static boolean duringSweep(BooleanSupplier damage) {
        boolean previous = insideSweep;
        insideSweep = true;
        try {
            return damage.getAsBoolean();
        } finally {
            insideSweep = previous;
        }
    }

    public static boolean isInsideSweep() {
        return insideSweep;
    }

    private static void beforeDamage(LivingDamageEvent.Pre event) {
        if (insideLoot || AeNativePowerHandler.isInsideOwnDamage() || AeFrostbite.isInsideOwnDamage()
                || !(event.getEntity() instanceof Mob mob)
                || !(mob.level() instanceof ServerLevel level)) {
            return;
        }

        DamageSource source = event.getSource();
        if (!source.is(DamageTypes.PLAYER_ATTACK) || !(source.getEntity() instanceof Player player)
                || source.getDirectEntity() != player) {
            return;
        }
        // The common tag admits modded bosses. Explicit vanilla classes keep the two vanilla bosses immune
        // even if a pack replaces the tag; untagged modded bosses need their pack to add them to c:bosses.
        if (mob instanceof WitherBoss || mob instanceof EnderDragon || mob.is(Tags.EntityTypes.BOSSES)) {
            return;
        }

        ItemStack weapon = player.getMainHandItem();
        // Mods may invoke Player's sweep routine for non-swords. The sweep bonus was settled for swords,
        // even though axes can carry Pilfer for their ordinary direct hits.
        if (!weapon.is(AeEnchantments.PILFER_ENCHANTABLE) || (insideSweep && !weapon.is(ItemTags.SWORDS))) {
            return;
        }
        ItemEnchantments enchantments = weapon.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int pilfer = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).get(AeEnchantments.PILFER)
            .map(enchantments::getLevel).orElse(0);
        if (!PilferChance.eligible(pilfer, insideSweep)) {
            return;
        }

        mob.getLootTable().ifPresent(table -> PENDING.computeIfAbsent(mob, ignored -> new ArrayDeque<>())
            .push(new PendingHit(source, table, mob.getLootTableSeed(), PilferChance.percent(pilfer, insideSweep))));
    }

    private static void afterDamage(LivingDamageEvent.Post event) {
        if (insideLoot || AeNativePowerHandler.isInsideOwnDamage() || AeFrostbite.isInsideOwnDamage()
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity mob = event.getEntity();
        Deque<PendingHit> pending = PENDING.get(mob);
        if (pending == null) {
            return;
        }
        for (var iterator = pending.iterator(); iterator.hasNext();) {
            PendingHit hit = iterator.next();
            if (hit.source() != event.getSource()) {
                continue;
            }
            iterator.remove();
            if (pending.isEmpty()) {
                PENDING.remove(mob);
            }
            if (event.getHealthDamage() > 0.0F
                    && level.getRandom().nextInt(100) < hit.chancePercent()) {
                dropOneStack(level, mob, hit);
            }
            return;
        }
    }

    private static void dropOneStack(ServerLevel level, LivingEntity mob, PendingHit hit) {
        // A loot modifier can execute arbitrary mod code. Suppress nested Pilfer procs throughout the roll
        // and spawn, even if that code deals another player-attributed hit.
        insideLoot = true;
        try {
            Player player = (Player) hit.source().getEntity();
            // ENTITY does not permit TOOL. Vanilla Looting reads ATTACKING_ENTITY's equipped weapon, while
            // DAMAGE_SOURCE exposes that same weapon. Adding TOOL would invalidate the context at creation.
            LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, mob)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, hit.source())
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .withLuck(player.getLuck())
                .create(LootContextParamSets.ENTITY);
            LootTable table = level.getServer().reloadableRegistries().getLootTable(hit.lootTable());
            List<ItemStack> drops = table.getRandomItems(params, hit.seed()).stream()
                .filter(stack -> !stack.isEmpty()).toList();
            if (!drops.isEmpty()) {
                mob.spawnAtLocation(level, drops.get(level.getRandom().nextInt(drops.size())));
            }
        } finally {
            insideLoot = false;
        }
    }

    private record PendingHit(DamageSource source, ResourceKey<LootTable> lootTable, long seed,
                              int chancePercent) {}
}
