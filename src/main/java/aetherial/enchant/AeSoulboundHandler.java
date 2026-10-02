package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import aetherial.rune.AeRunes;


/**
 * Soulbound: the item survives your death, and the backlash is that it arrives <b>spent</b>.
 *
 * <p>Section 9 groups this with the utility powers and says what earns them their place — the backlash. The
 * other two take the row Fortune already has; this one could not, because <b>Soulbound has no use to roll
 * on</b>. It is not swung, fired or mined with: the thing it does happens when its owner dies. So death is its
 * use, {@link BacklashAction#ON_DEATH} exists for it, and the roll is taken here.
 *
 * <p><b>What a backlash does is the user's own rule, and it is the better of the two obvious answers.</b> The
 * item is <i>not</i> lost. It comes back at 10% maximum integrity and about 75% durability wear, which keeps the enchantment's
 * promise and charges for it. Losing the item would have made a backlashing Soulbound strictly worse than no
 * Soulbound at all — the one row in section 7's table that punishes a player for owning an enchantment rather
 * than for leaning on it.
 *
 * <h2>Where the items live between death and respawn</h2>
 *
 * <p>They are taken out of the inventory at {@link LivingDeathEvent}, <b>before</b> {@code Player.die} drops
 * it, and written into the dying player's persistent data. {@link PlayerEvent.Clone} then reads them off the
 * <i>old</i> player — which is exactly what that event hands over — and puts them into the new one.
 *
 * <p>Taking them at death rather than filtering {@code LivingDropsEvent} is deliberate: by the time drops
 * exist the items are already out of the inventory and in the world, and anything that goes wrong afterwards
 * loses them. Nothing here ever has the item in only one place at a time.
 *
 * <p><b>With {@code keepInventory} on, this does nothing at all.</b> The items are not dropped, so there is
 * nothing to rescue, and a roll would be charging a player for a death the gamerule already forgave.
 */
public final class AeSoulboundHandler {
    /**
     * Where the rescued stacks wait, under the dying player's persistent data.
     *
     * <p>Namespaced, because persistent data is shared with every other mod on the server and a bare key like
     * {@code "items"} is a collision waiting to be somebody else's bug report.
     */
    private static final String STASH_KEY = "aetherial:soulbound_stash";

    private AeSoulboundHandler() {}

    /** Adds the soulbound listeners to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeSoulboundHandler::onDeath);
        gameBus.addListener(AeSoulboundHandler::onClone);
    }

    /**
     * Takes every soulbound stack out of the inventory before the death can drop it, rolling each for backlash.
     *
     * <p>The roll is per stack, which is the same rule the rest of the mod uses: more borrowed power carried
     * through one death is more exposure, not a single shared coin flip.
     */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        // Nothing is dropped, so nothing needs rescuing -- and a roll here would charge a player for a death
        // the gamerule already forgave.
        if (level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }

        Inventory inventory = player.getInventory();
        List<ItemStack> rescued = new ArrayList<>();

        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!isSoulbound(level, stack)) {
                continue;
            }

            AeBacklashRoll.Outcome outcome = AeBacklashRoll.roll(
                level.registryAccess(), stack, BacklashAction.ON_DEATH, AeBacklashDice.of(level));

            // Not cancelled, and there is nothing to cancel: the item is kept either way. What a firing
            // changes is the state it is kept in -- and what that state is belongs to BacklashEffects, beside
            // every other consequence, rather than to this handler.
            for (AeBacklashRoll.Firing firing : outcome.firings()) {
                BacklashEffects.apply(level, player, firing, stack, null);
            }

            rescued.add(stack);
            inventory.setItem(slot, ItemStack.EMPTY);
        }

        if (!rescued.isEmpty()) {
            stash(player, rescued);
        }
    }

    /**
     * Hands the rescued stacks to the player who just respawned.
     *
     * <p>Only on a death — {@code Clone} also fires when a player returns from the End, where nothing was
     * dropped and nothing is waiting.
     */
    private static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }

        Player revived = event.getEntity();
        if (!(revived.level() instanceof ServerLevel level)) {
            return;
        }

        for (ItemStack stack : unstash(event.getOriginal(), level.registryAccess())) {
            // add() before drop(): a player whose inventory is somehow full still gets the item, at their feet,
            // rather than having it quietly deleted by the enchantment that promised to keep it.
            if (!revived.getInventory().add(stack)) {
                revived.drop(stack, false);
            }
        }
    }

    private static boolean isSoulbound(ServerLevel level, ItemStack stack) {
        if (stack.isEmpty() || AeRunes.isRune(stack)) {
            return false;
        }

        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return false;
        }

        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.SOULBOUND)
            .map(holder -> enchantments.getLevel(holder) > 0)
            .orElse(false);
    }

    /**
     * Writes the rescued stacks into the player's persistent data.
     *
     * <p><b>26.2 has no {@code ItemStack.save} or {@code ItemStack.parse}</b> — a stack is written and read
     * through {@code ItemStack.CODEC} and a {@link RegistryOps}, because its data components are registry
     * content and cannot be serialised without a lookup. Code ported from a 1.21-era guide calls the old pair
     * and does not compile.
     */
    private static void stash(Player player, List<ItemStack> stacks) {
        RegistryOps<Tag> ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        ListTag list = new ListTag();

        for (ItemStack stack : stacks) {
            // A stack that will not encode is dropped rather than aborting the rest: losing one item to a
            // codec failure is bad, losing the player's whole rescued inventory to it is much worse.
            ItemStack.CODEC.encodeStart(ops, stack).result().ifPresent(list::add);
        }
        player.getPersistentData().put(STASH_KEY, list);
    }

    private static List<ItemStack> unstash(Player player, HolderLookup.Provider registries) {
        CompoundTag data = player.getPersistentData();
        List<ItemStack> stacks = new ArrayList<>();

        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        data.getList(STASH_KEY).ifPresent(list -> {
            for (Tag tag : list) {
                ItemStack.CODEC.parse(ops, tag).result().ifPresent(stacks::add);
            }
        });

        // Cleared whether or not anything parsed, so a stack this version cannot read is dropped once rather
        // than handed out again at every subsequent death.
        data.remove(STASH_KEY);
        return stacks;
    }
}
