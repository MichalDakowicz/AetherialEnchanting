package aetherial.ritual;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.enchant.InscriptionCost;
import aetherial.extract.Purse;
import aetherial.structure.ComponentRole;

/**
 * Section 16's inscription, staged: essence, experience and the pedestals' reagents are drawn in across the
 * ritual, and the glyph is written at its end.
 *
 * <p><b>The reagents are the part a player can watch being spent</b>, which is why they are instalments too and not
 * a lump at the end: the stacks on the pedestals shrink as the light pulls off them. An interruption leaves the
 * rest where they stand.
 */
public final class InscriptionRite implements AltarRite {
    private final Holder<Enchantment> enchantment;

    private final int level;

    private final AeInscription.Source source;

    private final RitualCost cost;

    /** For a choice the verdict has already allowed on this target. */
    public InscriptionRite(Holder<Enchantment> enchantment, int level, AeInscription.Source source,
                           InscriptionCost.Price price) {
        this.enchantment = enchantment;
        this.level = level;
        this.source = source;
        InscriptionCost.Ingredients needed = source == AeInscription.Source.CRAFT
            ? price.ingredients() : new InscriptionCost.Ingredients(0, 0, 0, 0);
        this.cost = new RitualCost(price.essence(), price.experience(),
            needed.lapis(), needed.amethyst(), needed.diamonds(), needed.tomes());
    }

    @Override
    public RitualKind kind() {
        return RitualKind.INSCRIPTION;
    }

    @Override
    public RitualTiming timing() {
        return AeRitualTiming.of(this.enchantment, this.level);
    }

    @Override
    public RitualCost cost() {
        return this.cost;
    }

    @Override
    public Optional<RitualInterruption> revalidate(ServerLevel level, AltarBlockEntity altar, Purse credited,
                                                   RitualCost paid) {
        // The offerings already drawn off the pedestals are credited back, for the same reason the purse is: the
        // verdict counts the whole recipe, and the question is whether the rest of it is still standing there.
        AeInscription.Offerings standing = AeInscription.offerings(level, altar);
        AeInscription.Offerings counted = new AeInscription.Offerings(
            standing.lapis() + paid.lapis(), standing.amethyst() + paid.amethyst(),
            standing.diamonds() + paid.diamonds(), standing.tomes() + paid.tomes(), standing.elytra(), standing.artifacts());

        AeInscription.Verdict verdict = AeInscription.check(level.registryAccess(), altar.item(), this.enchantment,
            this.level, this.source, altar.survey(level), counted, altar.library(level), credited);
        if (verdict.allowed()) {
            return Optional.empty();
        }
        return Optional.of(verdict == AeInscription.Verdict.NEEDS_CURRENCY
            ? RitualInterruption.CANNOT_PAY : RitualInterruption.ROOM_CHANGED);
    }

    @Override
    public void consume(ServerLevel level, AltarBlockEntity altar, RitualCost instalment) {
        AeInscription.consumeOfferings(level, altar.getBlockPos(),
            instalment.lapis(), instalment.amethyst(), instalment.diamonds(), instalment.tomes());
    }

    @Override
    public RiteOutcome complete(ServerLevel level, AltarBlockEntity altar, RitualParty party) {
        AeInscription.Result result =
            AeInscription.complete(level, altar, altar.item(), this.enchantment, this.level, this.source, party.purse().isFree());
        altar.itemContainer().setItem(0, result.output());
        return RiteOutcome.succeeded(switch (result.mending()) {
            case NONE -> "message.aetherial.inscription.succeeded";
            case FILED -> "message.aetherial.inscription.sealed_mending_filed";
            case OWED -> "message.aetherial.inscription.sealed_mending_owed";
        }, List.of());
    }

    @Override
    public ComponentRole focus() {
        return this.source == AeInscription.Source.LIBRARY ? ComponentRole.SHELF : ComponentRole.PEDESTAL;
    }

    @Override
    public RitualScene scene() {
        if (this.source == AeInscription.Source.LIBRARY) return RitualScene.LIVING_FOLIO;
        return this.level > this.enchantment.value().getMaxLevel()
            ? RitualScene.BORROWED_CROWN : RitualScene.GLYPH_LOOM;
    }

    @Override
    public RitualMotif motif() {
        return RitualMotif.forEnchantment(this.enchantment.unwrapKey().orElseThrow().identifier().toString());
    }

    @Override
    public java.util.List<net.minecraft.core.BlockPos> visualSources(ServerLevel level, AltarBlockEntity altar) {
        if (this.source != AeInscription.Source.LIBRARY) return AltarRite.super.visualSources(level, altar);
        var entry = aetherial.library.AeLibrary.entryOf(this.enchantment, this.level);
        return altar.shelves(level).stream().filter(shelf -> shelf.library().count(entry) > 0)
            .limit(1).map(aetherial.block.ShelfBlockEntity::getBlockPos).toList();
    }
}
