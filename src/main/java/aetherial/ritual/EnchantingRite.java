package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.EnchantingTab;
import aetherial.extract.Purse;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * The enchanting page's fourth offer, performed as a quick ritual — the user's answer: it costs essence as well
 * as levels and lapis, and plays out at the altar rather than in the click.
 *
 * <p><b>The offer is fixed at the commit</b>, borrowed level and all: it is what the page showed, and the seed moves
 * on at the end, as enchanting always moves it. Levels are charged as the experience points they are worth to this
 * player at the commit, so they can be taken in instalments like every other currency; the lapis is drawn from the
 * altar's well and then ritual storage as the ritual goes.
 *
 * <p><b>It needs its Brazier throughout.</b> The fourth offer exists only in a room with one, and an offer that
 * borrows a level past the cap needs the Braziers' reach for it — so pulling the Brazier out stops the rite, which
 * is the user's "required component removed".
 */
public final class EnchantingRite implements AltarRite {
    private final List<EnchantmentInstance> offer;

    private final RitualCost cost;

    private final boolean borrows;

    /** For an offer the menu has already checked the player can pay for. */
    public EnchantingRite(List<EnchantmentInstance> offer, RitualCost cost) {
        this.offer = List.copyOf(offer);
        this.cost = cost;
        this.borrows = this.offer.stream()
            .anyMatch(instance -> instance.level() > instance.enchantment().value().getMaxLevel());
    }

    @Override
    public RitualKind kind() {
        return RitualKind.ENCHANTING;
    }

    @Override
    public RitualTiming timing() {
        return this.offer.stream().map(instance -> AeRitualTiming.of(instance.enchantment(), instance.level()))
            .reduce(RitualTiming.STANDARD, RitualTiming::longer);
    }

    @Override
    public List<RitualMotif> motifs() {
        return RitualMotif.selection(this.offer.stream()
            .map(c -> c.enchantment().unwrapKey().orElseThrow().identifier().toString()).toList());
    }

    @Override
    public RitualCost cost() {
        return this.cost;
    }

    public List<EnchantmentInstance> offer() {
        return this.offer;
    }

    @Override
    public Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                                   RitualCost paid) {
        RoomSurvey room = altar.survey(level);
        if (!room.has(ComponentRole.BRAZIER) || (this.borrows && room.steps(ComponentRole.BRAZIER) < 1)) {
            return Optional.of(RitualInterruption.ROOM_CHANGED);
        }
        if (credited.essence() < this.cost.essence() || credited.experiencePoints() < this.cost.experience()
                || altar.lapisAvailable(level) + paid.lapis() < this.cost.lapis()) {
            return Optional.of(RitualInterruption.CANNOT_PAY);
        }
        return Optional.empty();
    }

    @Override
    public void consume(ServerLevel level, AltarBlockEntity altar, RitualCost instalment) {
        if (instalment.lapis() > 0 && !altar.spendLapis(level, instalment.lapis())) {
            throw new IllegalStateException("the lapis revalidated on this tick is gone");
        }
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        ItemStack item = altar.item();
        ItemStack result = item.getItem().applyEnchantments(item, this.offer);
        AeIntegrityGrant.ensureFor(level.registryAccess(), result);
        altar.itemContainer().setItem(0, result);
        // What only a player has: the seed moves on as enchanting always moves it, and the table's stat and
        // advancement count this as the enchanting it is. Nothing charged here -- the levels were instalments.
        party.player().ifPresent(player -> {
            player.onEnchantmentPerformed(result, 0);
            net.neoforged.neoforge.common.CommonHooks.onPlayerEnchantItem(player, result, this.offer);
            player.awardStat(Stats.ENCHANT_ITEM);
            CriteriaTriggers.ENCHANTED_ITEM.trigger(player, result, EnchantingTab.FOURTH_LEVELS);
        });
        return RiteOutcome.succeeded(this.borrows
            ? "message.aetherial.enchanting.rite_borrowed" : "message.aetherial.enchanting.rite_done", List.of());
    }

    @Override
    public ComponentRole focus() {
        return ComponentRole.BRAZIER;
    }
}
