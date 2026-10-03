package aetherial.enchant;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.extract.Purse;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.registry.AeItems;
import aetherial.structure.AltarScan;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/** The server-authoritative application of a freely chosen enchantment and result level. */
public final class AeInscription {
    public enum Source { CRAFT, LIBRARY }

    public enum Verdict {
        ALLOWED,
        NO_ITEM,
        ONE_ITEM_AT_A_TIME,
        CANNOT_HOLD_ENCHANTMENTS,
        NOT_SUPPORTED,
        INCOMPATIBLE,
        NEEDS_CONVERGENCE,
        ALREADY_AT_LEVEL,
        ABOVE_CEILING,
        NEEDS_VANILLA_CAP_FIRST,
        NEEDS_CRAFT_FOR_OVER_CAP,
        NEEDS_PEDESTALS,
        NEEDS_BRAZIER,
        NEEDS_MORE_BRAZIERS,
        NOT_IN_LIBRARY,
        NEEDS_ELYTRA,
        NEEDS_UNBONDED_BOOK,
        ALREADY_BONDED,
        NEEDS_INGREDIENTS,
        NEEDS_CURRENCY,
        NEEDS_RUNE_CARRIER,
        NEEDS_RUNE_INSCRIBER,
        WRONG_RUNE_POWER,
        NEEDS_ARTIFACT;

        public boolean allowed() {
            return this == ALLOWED;
        }
    }

    public record Offerings(int lapis, int amethyst, int diamonds, int tomes, int elytra,
                            java.util.Map<String, Integer> artifacts) {
        public Offerings {
            artifacts = java.util.Map.copyOf(artifacts);
        }

        public Offerings(int lapis, int amethyst, int diamonds, int tomes, int elytra) {
            this(lapis, amethyst, diamonds, tomes, elytra, java.util.Map.of());
        }

        public Offerings(int lapis, int amethyst, int diamonds, int tomes) {
            this(lapis, amethyst, diamonds, tomes, 0);
        }

        public static Offerings of(List<ItemStack> stacks) {
            int lapis = 0;
            int amethyst = 0;
            int diamonds = 0;
            int tomes = 0;
            int elytra = 0;
            java.util.Map<String, Integer> artifacts = new java.util.HashMap<>();
            for (ItemStack stack : stacks) {
                if (stack.is(Items.LAPIS_LAZULI)) lapis += stack.getCount();
                if (stack.is(Items.AMETHYST_SHARD)) amethyst += stack.getCount();
                if (stack.is(Items.DIAMOND)) diamonds += stack.getCount();
                if (stack.is(AeItems.AETHERIAL_TOME.get())) tomes += stack.getCount();
                if (stack.is(Items.ELYTRA)) elytra += stack.getCount();
                for (String path : aetherial.artifact.AeArtifacts.FINALS) {
                    if (stack.is(aetherial.artifact.AeArtifacts.item(path))) artifacts.merge(path, stack.getCount(), Integer::sum);
                }
            }
            return new Offerings(lapis, amethyst, diamonds, tomes, elytra, artifacts);
        }

        public boolean covers(InscriptionCost.Ingredients needed) {
            return this.lapis >= needed.lapis() && this.amethyst >= needed.amethyst()
                && this.diamonds >= needed.diamonds() && this.tomes >= needed.tomes();
        }
    }

    /**
     * @param mending what the seal did with the item's Mending, when this inscription wrote one — still-open 27,
     *                answered in {@link AeSealStrip}. {@link AeSealStrip.Outcome#NONE} for everything else.
     */
    public record Result(Verdict verdict, ItemStack output, AeSealStrip.Outcome mending) {
        public Result(Verdict verdict, ItemStack output) {
            this(verdict, output, AeSealStrip.Outcome.NONE);
        }

        public boolean succeeded() {
            return this.verdict.allowed();
        }
    }

    private AeInscription() {}

    /** Sorted identifiers make the screen's selection index mean the same enchantment on both sides. */
    public static List<Holder<Enchantment>> catalog(RegistryAccess access) {
        return access.lookupOrThrow(Registries.ENCHANTMENT).listElements()
            .map(holder -> (Holder<Enchantment>) holder)
            .sorted(Comparator.comparing(holder -> holder.unwrapKey().orElseThrow().identifier().toString()))
            .toList();
    }

    public static Offerings offerings(ServerLevel level, AltarBlockEntity altar) {
        return offerings(level, altar.getBlockPos());
    }

    public static Offerings offerings(Level level, BlockPos altar) {
        return Offerings.of(pedestals(level, altar).stream().map(PedestalBlockEntity::offering).toList());
    }

    public static InscriptionCost.Price price(ItemStack target, Holder<Enchantment> enchantment, int level,
                                               Source source) {
        int rarity = InscriptionCost.rarity(enchantment.value().getWeight(), enchantment.value().getAnvilCost());
        if (source == Source.LIBRARY) {
            return InscriptionCost.transfer(level, rarity);
        }
        int current = EnchantmentHelper.getEnchantmentsForCrafting(target).getLevel(enchantment);
        return InscriptionCost.craft(current, level, enchantment.value().getMaxLevel(), rarity);
    }

    public static Verdict check(RegistryAccess access, ItemStack target, Holder<Enchantment> enchantment, int level,
                                Source source, RoomSurvey room, Offerings offerings, Library library, Purse purse) {
        if (target.isEmpty()) return Verdict.NO_ITEM;
        if (target.getCount() != 1) return Verdict.ONE_ITEM_AT_A_TIME;
        boolean runePower = AeEnchantmentProfile.isRune(enchantment);
        boolean runeCarrier = aetherial.rune.AeRunes.isRune(target);
        if (runePower && source == Source.LIBRARY) return Verdict.NEEDS_RUNE_INSCRIBER;
        if (runePower && !runeCarrier) return Verdict.NEEDS_RUNE_CARRIER;
        if (runeCarrier && !runePower) return Verdict.WRONG_RUNE_POWER;
        if (runeCarrier && EnchantmentHelper.getEnchantmentsForCrafting(target).keySet().stream()
                .anyMatch(held -> !held.equals(enchantment))) return Verdict.WRONG_RUNE_POWER;
        boolean mantle = enchantment.is(AeEnchantments.PHANTOM_MANTLE);
        if (mantle && !AePhantomMantle.canBind(target)) return Verdict.NOT_SUPPORTED;
        if (mantle && target.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            return Verdict.ALREADY_BONDED;
        }
        if (target.is(Items.ENCHANTED_BOOK) && target.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)
                && !mantle) return Verdict.NEEDS_UNBONDED_BOOK;
        if (mantle && target.is(Items.ENCHANTED_BOOK)
                && !EnchantmentHelper.getEnchantmentsForCrafting(target).isEmpty()) {
            return Verdict.NEEDS_UNBONDED_BOOK;
        }
        if (!runeCarrier && !target.is(Items.BOOK) && !target.is(Items.ENCHANTED_BOOK)
                && !AeItemEnchantments.canHold(target)) {
            return Verdict.CANNOT_HOLD_ENCHANTMENTS;
        }
        if (!runeCarrier && !target.is(Items.BOOK) && !target.is(Items.ENCHANTED_BOOK)
                && !AeWidenings.canPlace(access, enchantment, target)) {
            return Verdict.NOT_SUPPORTED;
        }

        ItemEnchantments carried = EnchantmentHelper.getEnchantmentsForCrafting(target);
        int current = carried.getLevel(enchantment);
        if (level < 1 || level <= current) return Verdict.ALREADY_AT_LEVEL;
        if (level > 255 || level > AeCeilings.ceilingFor(access, enchantment)) return Verdict.ABOVE_CEILING;

        int vanillaMax = enchantment.value().getMaxLevel();
        if (source == Source.LIBRARY && level > vanillaMax) return Verdict.NEEDS_CRAFT_FOR_OVER_CAP;
        if (level > vanillaMax && (current != level - 1 || current < vanillaMax)) {
            return Verdict.NEEDS_VANILLA_CAP_FIRST;
        }

        for (Holder<Enchantment> other : carried.keySet()) {
            if (other.equals(enchantment) || Enchantment.areCompatible(other, enchantment)) continue;
            if (!AeCoexistence.canCoexist(access, other, enchantment)) return Verdict.INCOMPATIBLE;
            if (room.count(ComponentRole.PEDESTAL) < 4) return Verdict.NEEDS_CONVERGENCE;
        }

        if (!room.has(ComponentRole.PEDESTAL)) return Verdict.NEEDS_PEDESTALS;
        if (AeBacklash.canBacklash(access, enchantment, level) && !room.has(ComponentRole.BRAZIER)) {
            return Verdict.NEEDS_BRAZIER;
        }
        if (level > vanillaMax && level - vanillaMax > room.steps(ComponentRole.BRAZIER)) {
            return Verdict.NEEDS_MORE_BRAZIERS;
        }

        InscriptionCost.Price price = price(target, enchantment, level, source);
        String artifact = source == Source.CRAFT ? artifactFor(target, enchantment, level) : null;
        if (!purse.isFree() && artifact != null && offerings.artifacts().getOrDefault(artifact, 0) < 1) {
            return Verdict.NEEDS_ARTIFACT;
        }
        if (source == Source.LIBRARY) {
            if (current != 0) return Verdict.ALREADY_AT_LEVEL;
            if (!library.contains(AeLibrary.entryOf(enchantment, level))) return Verdict.NOT_IN_LIBRARY;
        } else {
            // Each distinct reagent needs a real offering surface. The square-root power curve is for
            // potency, not physical storage: charging sixteen pedestals for four stacks would make the
            // common recipe needlessly inaccessible.
            if (room.count(ComponentRole.PEDESTAL) < price.ingredients().types() + (mantle ? 1 : 0)
                    + (artifact != null ? 1 : 0)) {
                return Verdict.NEEDS_PEDESTALS;
            }
            if (!purse.isFree() && !offerings.covers(price.ingredients())) return Verdict.NEEDS_INGREDIENTS;
            if (!purse.isFree() && mantle && offerings.elytra() < 1) return Verdict.NEEDS_ELYTRA;
        }

        if (purse.essence() < price.essence() || purse.experiencePoints() < price.experience()) {
            return Verdict.NEEDS_CURRENCY;
        }
        return Verdict.ALLOWED;
    }

    /** The verdict, read off the real room: its survey, its pedestals and its shelves. */
    public static Verdict verdict(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack target,
                                  Holder<Enchantment> enchantment, int requestedLevel, Source source) {
        return check(level.registryAccess(), target, enchantment, requestedLevel, source, altar.survey(level),
            offerings(level, altar), altar.library(level), purse);
    }

    /** Rebuilds the verdict from the world immediately before any payment or offering moves. */
    public static Result perform(ServerLevel level, AltarBlockEntity altar, Purse purse, ItemStack target,
                                 Holder<Enchantment> enchantment, int requestedLevel, Source source) {
        Verdict verdict = verdict(level, altar, purse, target, enchantment, requestedLevel, source);
        if (!verdict.allowed()) return new Result(verdict, ItemStack.EMPTY);

        InscriptionCost.Price price = price(target, enchantment, requestedLevel, source);
        if (!purse.take(price.essence(), price.experience())) {
            return new Result(Verdict.NEEDS_CURRENCY, ItemStack.EMPTY);
        }
        if (!purse.isFree() && source == Source.CRAFT) {
            InscriptionCost.Ingredients needed = price.ingredients();
            consumeOfferings(level, altar.getBlockPos(),
                needed.lapis(), needed.amethyst(), needed.diamonds(), needed.tomes());
        }
        return complete(level, altar, target, enchantment, requestedLevel, source, purse.isFree());
    }

    /**
     * The half of {@link #perform} that happens once the price and the offerings are paid: a library copy is
     * taken, for that source, and the result is written.
     *
     * <p><b>Split out for section 3's staging</b>, where the currencies and the pedestals' reagents are drawn in
     * instalments across the ritual and this runs at its end. The library copy is not an instalment — it is the
     * enchantment being moved, so it moves once, with the result.
     *
     * @return the result, whose output the caller puts in the altar. The target is not modified.
     */
    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack target,
                                  Holder<Enchantment> enchantment, int requestedLevel, Source source) {
        return complete(level, altar, target, enchantment, requestedLevel, source, false);
    }

    public static Result complete(ServerLevel level, AltarBlockEntity altar, ItemStack target,
                                  Holder<Enchantment> enchantment, int requestedLevel, Source source, boolean free) {
        String artifact = source == Source.CRAFT ? artifactFor(target, enchantment, requestedLevel) : null;
        if (!free && artifact != null) {
            consume(pedestals(level, altar.getBlockPos()), aetherial.artifact.AeArtifacts.item(artifact), 1);
        }
        ItemStack transport = ItemStack.EMPTY;
        if (source == Source.LIBRARY) {
            // A validated take on this server tick cannot fail without a second writer changing the shelf
            // inside the purse call. Keep that invariant explicit rather than silently minting a copy.
            var entry = AeLibrary.entryOf(enchantment, requestedLevel);
            transport = free ? altar.copyBook(level, entry) : altar.takeBook(level, entry);
            if (transport.isEmpty()) {
                throw new IllegalStateException("library changed during an inscription");
            }
        }
        ItemStack output = writeResult(level.registryAccess(), target, enchantment, requestedLevel);
        if (enchantment.is(AeEnchantments.PHANTOM_MANTLE)) {
            if (source == Source.CRAFT) {
                ItemStack elytra = free ? offeredElytra(level, altar.getBlockPos()) : consumeElytra(level, altar.getBlockPos());
                AePhantomMantle.bind(output, elytra.getDamageValue());
            } else {
                if (!transport.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)) {
                    throw new IllegalStateException("a Phantom Mantle library book has no bonded elytra");
                }
                AePhantomMantle.bind(output, AePhantomMantle.wear(transport));
            }
        }

        // The seal takes Mending with it, on the step that writes the seal and no other. Detected from the
        // stacks rather than re-derived from the level, so it follows whatever writeResult actually did -- an
        // item that could not be sealed (already unbreakable, not damageable) keeps its Mending.
        AeSealStrip.Outcome mending = !AeUnbreakable.isSealedByAltar(target) && AeUnbreakable.isSealedByAltar(output)
            ? AeSealStrip.onSeal(level, altar, output, free)
            : AeSealStrip.Outcome.NONE;
        return new Result(Verdict.ALLOWED, output, mending);
    }

    /**
     * Draws exactly these counts of each reagent off the room's pedestals.
     *
     * <p>All at once for an instant {@link #perform}; a checkpoint's share at a time under staging, which is what
     * lets a player watch the stacks shrink while the glyph forms, and what leaves the rest on the pedestals when
     * the ritual is interrupted. Throws when the pedestals hold less — every caller has just asked the verdict,
     * which counted them.
     */
    public static void consumeOfferings(Level level, BlockPos altar, int lapis, int amethyst, int diamonds,
                                        int tomes) {
        List<PedestalBlockEntity> pedestals = pedestals(level, altar);
        consume(pedestals, Items.LAPIS_LAZULI, lapis);
        consume(pedestals, Items.AMETHYST_SHARD, amethyst);
        consume(pedestals, Items.DIAMOND, diamonds);
        consume(pedestals, AeItems.AETHERIAL_TOME.get(), tomes);
    }

    private static ItemStack consumeElytra(Level level, BlockPos altar) {
        for (PedestalBlockEntity pedestal : pedestals(level, altar)) {
            if (pedestal.offering().is(Items.ELYTRA)) {
                ItemStack consumed = pedestal.offering().copyWithCount(1);
                pedestal.consume(1);
                return consumed;
            }
        }
        throw new IllegalStateException("validated elytra disappeared during Phantom Mantle inscription");
    }

    private static ItemStack offeredElytra(Level level, BlockPos altar) {
        // Preserve a displayed glider's wear without spending it; an absent Creative ingredient starts fresh.
        return pedestals(level, altar).stream().map(PedestalBlockEntity::offering)
            .filter(stack -> stack.is(Items.ELYTRA)).findFirst().map(stack -> stack.copyWithCount(1))
            .orElseGet(() -> new ItemStack(Items.ELYTRA));
    }

    private static ItemStack writeResult(RegistryAccess access, ItemStack target,
                                         Holder<Enchantment> enchantment, int requestedLevel) {
        ItemStack output = target.is(Items.BOOK) ? target.transmuteCopy(Items.ENCHANTED_BOOK) : target.copy();
        ItemEnchantments.Mutable changed = new ItemEnchantments.Mutable(
            EnchantmentHelper.getEnchantmentsForCrafting(output));
        changed.set(enchantment, requestedLevel);
        EnchantmentHelper.setEnchantments(output, changed.toImmutable());
        if (aetherial.rune.AeRunes.isRune(output)) {
            output.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
        }

        if (!output.is(Items.ENCHANTED_BOOK) && !aetherial.rune.AeRunes.isRune(output)) {
            if (enchantment.is(Enchantments.UNBREAKING)
                    && UnbreakableSeal.sealsAt(requestedLevel, enchantment.value().getMaxLevel(),
                        AeCeilings.ceilingFor(access, enchantment))) {
                AeUnbreakable.seal(output);
            }
            AeIntegrityGrant.ensureFor(access, output);
        }
        return output;
    }

    public static String artifactFor(ItemStack target, Holder<Enchantment> enchantment, int requestedLevel) {
        var key = enchantment.unwrapKey().orElseThrow().identifier();
        if (!key.getNamespace().equals("aetherial")) return null;
        int current = EnchantmentHelper.getEnchantmentsForCrafting(target).getLevel(enchantment);
        return aetherial.artifact.AeArtifactGates.requirement(key.getPath(), current, requestedLevel);
    }

    private static List<PedestalBlockEntity> pedestals(Level level, BlockPos altar) {
        List<PedestalBlockEntity> result = new ArrayList<>();
        for (var pos : AltarScan.componentsOf(level, altar, ComponentRole.PEDESTAL)) {
            if (level.getBlockEntity(pos) instanceof PedestalBlockEntity pedestal) {
                result.add(pedestal);
            }
        }
        return result;
    }

    private static void consume(List<PedestalBlockEntity> pedestals, Item item, int count) {
        int remaining = count;
        for (PedestalBlockEntity pedestal : pedestals) {
            if (remaining <= 0) break;
            if (pedestal.offering().is(item)) {
                int taken = Math.min(remaining, pedestal.offering().getCount());
                pedestal.consume(taken);
                remaining -= taken;
            }
        }
        if (remaining != 0) {
            throw new IllegalStateException("validated pedestal offerings changed during inscription");
        }
    }
}
