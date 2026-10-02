package aetherial.artifact;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import aetherial.registry.AeAttachments;

/** Actual-death rewards, deliberately outside Pilfer's repeatable loot-table rolls. */
public final class AeArtifactRewards {
    private AeArtifactRewards() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeArtifactRewards::onDrops);
    }

    private static void onDrops(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) return;
        Entity killer = event.getSource().getEntity();
        boolean playerCredited = victim.getKillCredit() instanceof Player || killer instanceof Player;
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(victim.getType());
        if (!typeId.getNamespace().equals("minecraft")) return;
        String mob = typeId.getPath();
        int magmaSize = victim instanceof MagmaCube cube ? cube.getSize() : 0;
        String path = ArtifactRewardPool.reward(mob, magmaSize, playerCredited,
            victim.getData(AeAttachments.RISEN_RETURNED), victim.getRandom().nextDouble());
        if (path != null) {
            event.getDrops().add(new ItemEntity(level, victim.getX(), victim.getY(), victim.getZ(),
                new ItemStack(AeArtifacts.item(path))));
        }
    }
}
