package aetherial.client;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.enchant.AeAimAssist;
import aetherial.enchant.AeAimAssistArrow;
import aetherial.enchant.AeEnchantments;

/** Shooter-local outlines: a preview during aim, then the arrow's synced lock until impact. */
public final class AimAssistHighlights {
    private static ClientLevel currentLevel;
    private static Set<Integer> highlighted = Set.of();

    private AimAssistHighlights() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(AimAssistHighlights::tick);
    }

    public static boolean highlights(Entity entity) {
        return entity.level() == currentLevel && highlighted.contains(entity.getId());
    }

    private static void tick(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        ClientLevel level = client.level;
        LocalPlayer player = client.player;
        if (level == null || player == null) {
            currentLevel = null;
            highlighted = Set.of();
            return;
        }

        Set<Integer> targets = new HashSet<>();
        ItemStack weapon = aimingWeapon(player);
        boolean bowAiming = player.isUsingItem() && weapon.is(ItemTags.BOW_ENCHANTABLE);
        boolean crossbowAiming = weapon.is(ItemTags.CROSSBOW_ENCHANTABLE)
            && (player.isUsingItem() || CrossbowItem.isCharged(weapon));
        if (bowAiming || crossbowAiming) {
            LivingEntity preview = AeAimAssist.target(level, player, weapon, AeAimAssist.level(level, weapon));
            if (preview != null) {
                targets.add(preview.getId());
            }
        }

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof AbstractArrow arrow && arrow.getOwner() == player) {
                int targetId = ((AeAimAssistArrow)arrow).aetherial$targetId();
                if (targetId >= 0 && level.getEntity(targetId) instanceof LivingEntity target && target.isAlive()) {
                    targets.add(targetId);
                }
            }
        }
        currentLevel = level;
        highlighted = targets;
    }

    private static ItemStack aimingWeapon(LocalPlayer player) {
        if (player.isUsingItem()) {
            return player.getUseItem();
        }
        ItemStack mainHand = player.getMainHandItem();
        if (mainHand.is(AeEnchantments.AIM_ASSIST_ENCHANTABLE)
                && mainHand.is(ItemTags.CROSSBOW_ENCHANTABLE) && CrossbowItem.isCharged(mainHand)) {
            return mainHand;
        }
        ItemStack offHand = player.getOffhandItem();
        return offHand.is(AeEnchantments.AIM_ASSIST_ENCHANTABLE)
                && offHand.is(ItemTags.CROSSBOW_ENCHANTABLE) && CrossbowItem.isCharged(offHand)
            ? offHand : ItemStack.EMPTY;
    }
}
