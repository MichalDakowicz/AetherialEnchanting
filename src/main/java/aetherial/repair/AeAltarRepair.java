package aetherial.repair;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.Level;

import aetherial.block.PedestalBlockEntity;
import aetherial.enchant.AePhantomMantle;
import aetherial.extract.Purse;
import aetherial.structure.AltarScan;
import aetherial.structure.ComponentRole;

/** The repair quote shared by the screen and the server. Pedestals and the player's purse remain authoritative. */
public final class AeAltarRepair {
    public enum Pool { ITEM, WINGS }

    public enum Verdict {
        READY, NO_ITEM, ONE_ITEM_AT_A_TIME, NOT_DAMAGEABLE, NO_WINGS, FULL,
        NEEDS_PEDESTAL, NEEDS_MATERIAL, NEEDS_ESSENCE
    }

    public record Use(BlockPos pos, ItemStack stack, int count) {}

    public record Quote(Verdict verdict, Pool pool, int restored, int essence, List<Use> uses,
                        ItemStack material) {
        public boolean allowed() {
            return this.verdict == Verdict.READY;
        }

        public int materialCount() {
            return this.uses.stream().mapToInt(Use::count).sum();
        }
    }

    private AeAltarRepair() {}

    public static Quote quote(Level level, BlockPos altar, RegistryAccess access, ItemStack target,
                              Pool pool, Purse purse) {
        return quote(level, access, target, pool, purse,
            AltarScan.componentsOf(level, altar, ComponentRole.PEDESTAL));
    }

    /**
     * The open menu already discovered its pedestals. Reuse those positions while drawing the quote, but read
     * each pedestal's current offering so changing materials is reflected without a room-wide scan per frame.
     * The server uses the altar-position overload at commit and separately scans at checkpoints to catch room
     * changes.
     */
    public static Quote quote(Level level, RegistryAccess access, ItemStack target, Pool pool, Purse purse,
                              List<BlockPos> positions) {
        if (target.isEmpty()) return refused(Verdict.NO_ITEM, pool, ItemStack.EMPTY);
        if (target.getCount() != 1) return refused(Verdict.ONE_ITEM_AT_A_TIME, pool, ItemStack.EMPTY);
        if (pool == Pool.WINGS && !AePhantomMantle.isMantle(access, target)) {
            return refused(Verdict.NO_WINGS, pool, new ItemStack(Items.PHANTOM_MEMBRANE));
        }
        if (pool == Pool.ITEM && !target.isDamageableItem()) {
            return refused(Verdict.NOT_DAMAGEABLE, pool, ItemStack.EMPTY);
        }

        int wear = pool == Pool.WINGS ? AePhantomMantle.wear(target) : target.getDamageValue();
        if (wear <= 0) return refused(Verdict.FULL, pool, materialHint(target, pool));

        if (positions.isEmpty()) return refused(Verdict.NEEDS_PEDESTAL, pool, materialHint(target, pool));

        if (purse.isFree()) return new Quote(Verdict.READY, pool, wear, 0, List.of(), materialHint(target, pool));

        List<Use> uses = new ArrayList<>();
        int remaining = wear;
        ItemStack material = ItemStack.EMPTY;
        Repairable repairable = target.get(DataComponents.REPAIRABLE);
        for (BlockPos pos : positions) {
            if (!(level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal)) continue;
            ItemStack offered = pedestal.offering();
            if (offered.isEmpty()) continue;
            boolean regular = pool == Pool.WINGS ? offered.is(Items.PHANTOM_MEMBRANE)
                : target.isValidRepairItem(offered);
            boolean donor = pool == Pool.ITEM
                && (repairable == null || repairable.items().stream().findAny().isEmpty())
                && offered.is(target.getItem());
            if (!regular && !donor) continue;

            int perItem = donor
                ? Math.max(1, offered.getMaxDamage() - offered.getDamageValue() + target.getMaxDamage() * 12 / 100)
                : RepairCost.materialRepair(pool == Pool.WINGS ? AePhantomMantle.MAX_DAMAGE : target.getMaxDamage());
            int count = (int) Math.min(offered.getCount(), ((long) remaining + perItem - 1) / perItem);
            if (count == 0) break;
            uses.add(new Use(pos, offered.copy(), count));
            if (material.isEmpty()) material = offered.copyWithCount(1);
            remaining = (int) Math.max(0L, (long) remaining - (long) count * perItem);
            if (remaining == 0) break;
        }
        if (uses.isEmpty()) return refused(Verdict.NEEDS_MATERIAL, pool, materialHint(target, pool));
        int restored = wear - remaining;
        int essence = RepairCost.essence(restored);
        return new Quote(purse.essence() >= essence ? Verdict.READY : Verdict.NEEDS_ESSENCE,
            pool, restored, essence, List.copyOf(uses), material);
    }

    private static Quote refused(Verdict verdict, Pool pool, ItemStack material) {
        return new Quote(verdict, pool, 0, 0, List.of(), material);
    }

    private static ItemStack materialHint(ItemStack target, Pool pool) {
        if (pool == Pool.WINGS) return new ItemStack(Items.PHANTOM_MEMBRANE);
        Repairable repairable = target.get(DataComponents.REPAIRABLE);
        if (repairable != null) {
            return repairable.items().stream().findFirst()
                .map(item -> new ItemStack(item.value())).orElseGet(() -> new ItemStack(target.getItem()));
        }
        return new ItemStack(target.getItem());
    }

    /** A committed quote keeps its material identity and count; later additions do not change its price. */
    public static boolean materialsStillPresent(Level level, BlockPos altar, Quote quote) {
        List<BlockPos> positions = AltarScan.componentsOf(level, altar, ComponentRole.PEDESTAL);
        if (positions.isEmpty()) return false;
        for (Use use : quote.uses()) {
            if (!positions.contains(use.pos())
                    || !(level.getBlockEntity(use.pos()) instanceof PedestalBlockEntity pedestal)
                    || !ItemStack.matches(pedestal.offering(), use.stack())
                    || pedestal.offering().getCount() < use.count()) {
                return false;
            }
        }
        return true;
    }

    public static void consume(Level level, Quote quote) {
        for (Use use : quote.uses()) {
            ((PedestalBlockEntity) level.getBlockEntity(use.pos())).consume(use.count());
        }
    }
}
