package aetherial.enchant;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.Level;

/**
 * The enchanting page's offers, made by <b>vanilla's own functions</b> — {@code getEnchantmentCost} and
 * {@code selectEnchantment} — in the order vanilla's {@code EnchantmentMenu} calls them, from the player's own
 * enchantment seed.
 *
 * <p><b>Reusing vanilla rather than writing a second table is the point</b>: an offer here is exactly an offer the
 * enchanting table would have made at that many bookshelves, so every datapack that changes what the table can
 * roll — {@code #minecraft:in_enchanting_table}, an enchantment's weight — changes this page the same way. What
 * the altar adds is around the offers, never inside them: the room as the bookshelves, the price rule, the reroll,
 * and showing every enchantment an offer will give instead of one clue.
 *
 * <p><b>Both sides call {@link #offer}.</b> The server sends the three costs and the seed; the client computes the
 * lists from them with the same function, so the screen can show all of an offer without a payload of its own.
 * {@code selectEnchantment} is deterministic in the random it is handed, and the registry and its tags are synced.
 * The server still recomputes everything on the click — the list the client drew is a display.
 */
public final class AeEnchantingTable {
    private AeEnchantingTable() {}

    /**
     * The four offers' level requirements, 0 where there is no offer.
     *
     * <p>The first three mirror vanilla's loop exactly, including the NeoForge hook other mods use to adjust an
     * offer's level, so a mod that tunes the enchanting table tunes this too. <b>The fourth is drawn after them from
     * the same random</b>, so it is as fixed by the seed as they are; it is the altar's own and is not passed to the
     * hook, which other mods wrote for slots 0 to 2. It exists only in a room with a Brazier. Server side in
     * practice; the client is sent these.
     */
    public static int[] costs(Level level, BlockPos pos, ItemStack item, int seed, int power, boolean fourthUnlocked) {
        int[] costs = new int[EnchantingTab.OFFERS];
        if (item.isEmpty() || !item.isEnchantable()) {
            return costs;
        }
        RandomSource random = RandomSource.create();
        random.setSeed(seed);
        for (int slot = 0; slot < EnchantingTab.VANILLA_OFFERS; slot++) {
            costs[slot] = EnchantmentHelper.getEnchantmentCost(random, slot, power, item);
            if (costs[slot] < slot + 1) {
                costs[slot] = 0;
            }
            costs[slot] = net.neoforged.neoforge.event.EventHooks.onEnchantmentLevelSet(level, pos, slot, power,
                item, costs[slot]);
        }
        if (fourthUnlocked) {
            int first = random.nextInt(8);
            int second = random.nextInt(EnchantingTab.fourthBookcases(power) + 1);
            costs[EnchantingTab.FOURTH] = EnchantingTab.fourthRequirement(first, second, power);
        }
        return costs;
    }

    /**
     * Every enchantment one offer will give — vanilla's {@code getEnchantmentList}, verbatim in its effect.
     *
     * <p>Seeded with the seed plus the slot, as vanilla seeds it, and a book loses one enchantment at random when
     * it would otherwise take several, as vanilla's does.
     */
    public static List<EnchantmentInstance> offer(RegistryAccess access, ItemStack item, int seed, int slot,
                                                  int cost) {
        return offer(access, item, seed, slot, cost, 0);
    }

    /**
     * The same, with the room's Brazier reach — which the fourth offer needs to raise an enchantment past the cap.
     *
     * <p><b>The raise is drawn from the offer's own random, after the list</b>, so it is part of the offer: the
     * client shows the raised level, and a reroll is the only way to draw again. It picks among the enchantments
     * sitting exactly at their vanilla cap with a declared ceiling above it, and only when the Braziers reach one
     * level past the cap — the same reach an inscription of that level would need.
     */
    public static List<EnchantmentInstance> offer(RegistryAccess access, ItemStack item, int seed, int slot,
                                                  int cost, int brazierReach) {
        if (cost <= 0 || item.isEmpty() || !item.isEnchantable()) {
            return List.of();
        }
        RandomSource random = RandomSource.create();
        random.setSeed(seed + slot);
        Optional<HolderSet.Named<Enchantment>> table =
            access.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE);
        if (table.isEmpty()) {
            return List.of();
        }
        List<EnchantmentInstance> list = EnchantmentHelper.selectEnchantment(random, item, cost, table.get().stream());
        if (item.is(Items.BOOK) && list.size() > 1) {
            list.remove(random.nextInt(list.size()));
        }
        if (slot == EnchantingTab.FOURTH && brazierReach >= 1) {
            raiseOne(access, list, random);
        }
        return list;
    }

    /** The fourth offer's borrowed level, when the seed grants one. */
    private static void raiseOne(RegistryAccess access, List<EnchantmentInstance> list, RandomSource random) {
        List<Integer> eligible = new java.util.ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            EnchantmentInstance instance = list.get(index);
            int max = instance.enchantment().value().getMaxLevel();
            if (instance.level() == max && AeCeilings.ceilingFor(access, instance.enchantment()) > max) {
                eligible.add(index);
            }
        }
        int pick = EnchantingTab.overCapPick(random.nextDouble(), random.nextDouble(), eligible.size());
        if (pick >= 0) {
            int index = eligible.get(pick);
            EnchantmentInstance raised = list.get(index);
            list.set(index, new EnchantmentInstance(raised.enchantment(), raised.level() + 1));
        }
    }
}
