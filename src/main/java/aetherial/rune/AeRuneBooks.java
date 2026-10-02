package aetherial.rune;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.registry.AeDataComponents;

/** Old books are migrated into physical carriers; they are never a second Rune Inscriber input type. */
public final class AeRuneBooks {
    private AeRuneBooks() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeRuneBooks::onLogin);
        bus.addListener(AeRuneBooks::onTick);
    }

    public static boolean hasRunePower(ItemStack stack) {
        return stack.is(Items.ENCHANTED_BOOK)
            && AeRunes.enchantments(stack).keySet().stream().anyMatch(AeEnchantmentProfile::isRune);
    }

    /**
     * A mixed legacy book must retain its ordinary cargo as well as each Rune power. Returning separate
     * physical stacks prevents silently discarding either half; this one-time migration charges no blanks.
     * An old unbonded Mantle remains unbonded, so migration cannot grant physical wings that never existed.
     */
    public static List<ItemStack> migrate(ItemStack book) {
        if (!hasRunePower(book)) return List.of();
        ItemEnchantments carried = AeRunes.enchantments(book);
        ItemEnchantments.Mutable ordinary = new ItemEnchantments.Mutable(carried);
        List<ItemStack> carriers = new ArrayList<>();
        for (var power : carried.keySet()) {
            if (!AeEnchantmentProfile.isRune(power)) continue;
            ItemStack rune = AeRunes.create(power, carried.getLevel(power));
            if (power.is(AeEnchantments.PHANTOM_MANTLE) && book.has(AeDataComponents.PHANTOM_GLIDER_WEAR)) {
                AePhantomMantle.bind(rune, AePhantomMantle.wear(book));
            }
            if (book.has(DataComponents.CUSTOM_NAME)) rune.set(DataComponents.CUSTOM_NAME, book.get(DataComponents.CUSTOM_NAME));
            carriers.add(rune);
            ordinary.set(power, 0);
        }
        if (!ordinary.toImmutable().isEmpty()) {
            ItemStack remaining = book.copyWithCount(1);
            remaining.set(DataComponents.STORED_ENCHANTMENTS, ordinary.toImmutable());
            remaining.remove(AeDataComponents.PHANTOM_GLIDER_WEAR);
            carriers.addFirst(remaining);
        }
        List<ItemStack> copies = new ArrayList<>();
        for (int copy = 0; copy < book.getCount(); copy++) {
            for (ItemStack carrier : carriers) copies.add(carrier.copy());
        }
        return copies;
    }

    public static void migrateInventory(Player player) {
        var inventory = player.getInventory();
        boolean changed = false;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            List<ItemStack> converted = migrate(inventory.getItem(slot));
            if (converted.isEmpty()) continue;
            inventory.setItem(slot, converted.getFirst());
            for (int extra = 1; extra < converted.size(); extra++) {
                // Vanilla splits by stack limits and drops overflow when no slot remains. Never overwrite
                // another stack to make migration fit; disabling the immediate packet also supports mock players.
                inventory.placeItemBackInInventory(converted.get(extra), false);
            }
            changed = true;
        }
        if (changed) inventory.setChanged();
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) migrateInventory(player);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.tickCount % 20 == 0) migrateInventory(player);
    }
}
