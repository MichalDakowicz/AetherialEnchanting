package aetherial.enchant;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.extract.Purse;
import aetherial.registry.AeBlocks;
import aetherial.structure.AltarScan;
import aetherial.structure.ComponentRole;

/** Plans an entire recipe before launching a single visible offering, so a short bin never half-prepares it. */
public final class AeOfferingPreparation {
    public enum Result {
        LAUNCHED, ALREADY_READY, IN_PROGRESS, INVALID_RECIPE, NO_STORAGE, INSUFFICIENT_STOCK, NO_FREE_PEDESTAL
    }

    private record Move(RitualStorageBlockEntity storage, int slot, int count, BlockPos destination) {}

    private AeOfferingPreparation() {}

    public static Result prepare(ServerLevel level, AltarBlockEntity altar, ItemStack target,
                                 Holder<Enchantment> enchantment, int requestedLevel) {
        return prepare(level, altar, target, enchantment, requestedLevel, false);
    }

    public static Result prepare(ServerLevel level, AltarBlockEntity altar, ItemStack target,
                                 Holder<Enchantment> enchantment, int requestedLevel, boolean free) {
        // Creative can commit directly: moving stock to satisfy a waived recipe would still spend materials.
        if (free) return AeInscription.verdict(level, altar, Purse.free(), target, enchantment, requestedLevel,
            AeInscription.Source.CRAFT).allowed() ? Result.ALREADY_READY : Result.INVALID_RECIPE;
        InscriptionCost.Price price;
        try {
            price = AeInscription.price(target, enchantment, requestedLevel, AeInscription.Source.CRAFT);
        } catch (IllegalArgumentException invalid) {
            return Result.INVALID_RECIPE;
        }
        var need = price.ingredients();
        var verdict = AeInscription.check(level.registryAccess(), target, enchantment, requestedLevel,
            AeInscription.Source.CRAFT, altar.survey(level),
            new AeInscription.Offerings(64, 64, 64, 1, 1, AeInscription.offerings(level, altar).artifacts()), altar.library(level),
            Purse.readOnly(Integer.MAX_VALUE, Integer.MAX_VALUE));
        if (!verdict.allowed()) return Result.INVALID_RECIPE;

        List<PedestalBlockEntity> pedestals = new ArrayList<>();
        for (BlockPos pos : AltarScan.componentsOf(level, altar.getBlockPos(), ComponentRole.PEDESTAL)) {
            if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) pedestals.add(pedestal);
        }
        List<RitualStorageBlockEntity> storages = new ArrayList<>();
        BlockPos centre = altar.getBlockPos();
        int radius = AltarScan.RADIUS;
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-radius, -radius, -radius),
                                                   centre.offset(radius, radius, radius))) {
            if (level.getBlockState(pos).is(AeBlocks.RITUAL_STORAGE.get())
                    && level.getBlockEntity(pos) instanceof RitualStorageBlockEntity storage) {
                storages.add(storage);
            }
        }
        int[] required = {need.lapis(), need.amethyst(), need.diamonds(), need.tomes()};
        var current = AeInscription.Offerings.of(pedestals.stream().map(PedestalBlockEntity::offering).toList());
        int[] present = {current.lapis(), current.amethyst(), current.diamonds(), current.tomes()};
        int missing = 0;
        for (int slot = 0; slot < 4; slot++) missing += Math.max(0, required[slot] - present[slot]);
        if (missing == 0) return Result.ALREADY_READY;
        if (storages.isEmpty()) return Result.NO_STORAGE;
        for (RitualStorageBlockEntity storage : storages) {
            for (var flight : storage.flights()) {
                if (pedestals.stream().anyMatch(pedestal -> pedestal.getBlockPos().equals(flight.destination()))) {
                    return Result.IN_PROGRESS;
                }
            }
        }

        List<Move> plan = new ArrayList<>();
        Map<PedestalBlockEntity, Integer> assigned = new HashMap<>();
        Map<RitualStorageBlockEntity, int[]> reserved = new HashMap<>();
        for (int slot = 0; slot < 4; slot++) {
            int remaining = Math.max(0, required[slot] - present[slot]);
            if (remaining == 0) continue;
            int stock = 0;
            for (RitualStorageBlockEntity storage : storages) stock += storage.available(slot);
            if (stock < remaining) return Result.INSUFFICIENT_STOCK;
            for (PedestalBlockEntity pedestal : pedestals) {
                if (remaining == 0) break;
                if (!pedestal.offering().is(RitualStorageBlockEntity.itemAt(slot))) continue;
                remaining = assign(storages, reserved, plan, assigned, pedestal, slot, remaining);
            }
            for (PedestalBlockEntity pedestal : pedestals) {
                if (remaining == 0) break;
                if (!pedestal.isEmpty() || assigned.containsKey(pedestal)) continue;
                remaining = assign(storages, reserved, plan, assigned, pedestal, slot, remaining);
            }
            if (remaining != 0) return Result.NO_FREE_PEDESTAL;
        }
        long startsAt = level.getGameTime() + 2;
        for (int index = 0; index < plan.size(); index++) {
            Move move = plan.get(index);
            move.storage().launch(move.slot(), move.count(), move.destination(), startsAt + index * 5L);
        }
        return Result.LAUNCHED;
    }

    private static int assign(List<RitualStorageBlockEntity> storages,
                              Map<RitualStorageBlockEntity, int[]> reserved, List<Move> plan,
                              Map<PedestalBlockEntity, Integer> assigned, PedestalBlockEntity pedestal,
                              int slot, int remaining) {
        int incoming = assigned.getOrDefault(pedestal, 0);
        int room = RitualStorageBlockEntity.itemAt(slot).getDefaultMaxStackSize()
            - pedestal.offering().getCount() - incoming;
        for (RitualStorageBlockEntity storage : storages) {
            if (room <= 0 || remaining <= 0) break;
            int[] bySlot = reserved.computeIfAbsent(storage, ignored -> new int[4]);
            if (!pedestal.isEmpty() && !ItemStack.isSameItemSameComponents(
                    pedestal.offering(), storage.stored(slot))) continue;
            if (incoming > 0) {
                Move earlier = plan.stream().filter(move -> move.destination().equals(pedestal.getBlockPos()))
                    .findFirst().orElseThrow();
                if (!ItemStack.isSameItemSameComponents(earlier.storage().stored(slot), storage.stored(slot))) {
                    continue;
                }
            }
            int count = Math.min(Math.min(room, remaining), storage.available(slot) - bySlot[slot]);
            if (count <= 0) continue;
            plan.add(new Move(storage, slot, count, pedestal.getBlockPos()));
            bySlot[slot] += count;
            incoming += count;
            room -= count;
            remaining -= count;
        }
        if (incoming > 0) assigned.put(pedestal, incoming);
        return remaining;
    }
}
