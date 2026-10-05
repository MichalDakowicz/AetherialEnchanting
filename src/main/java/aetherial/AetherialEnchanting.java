package aetherial;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import aetherial.data.AeDataGeneration;
import aetherial.enchant.AeBacklashHandler;
import aetherial.enchant.AeSoulboundHandler;
import aetherial.enchant.AeTimber;
import aetherial.enchant.AeUnenchantCommand;
import aetherial.enchant.AeUtilityHandler;
import aetherial.enchant.AeNativePowerHandler;
import aetherial.enchant.AePilferHandler;
import aetherial.enchant.AeRenewalHandler;
import aetherial.enchant.AePhantomMantleWorkstations;
import aetherial.enchant.AeGrindstoneHandler;
import aetherial.enchant.AeAutoLoader;
import aetherial.enchant.AeFurrow;
import aetherial.enchant.AeFragility;
import aetherial.enchant.AeSlipperyHands;
import aetherial.enchant.AeBurden;
import aetherial.enchant.AeOverreach;
import aetherial.enchant.AeDusk;
import aetherial.enchant.AeHarvester;
import aetherial.enchant.AeReplanter;
import aetherial.integrity.AeIntegrityHandler;
import aetherial.essence.AeEssenceCommand;
import aetherial.essence.AeCaveEssence;
import aetherial.essence.AeEssenceSources;
import aetherial.gametest.AeGameTests;
import aetherial.registry.AeRegistries;

/**
 * Entry point for Aetherial Enchanting.
 *
 * <p>The mod raises the ceiling on a chosen set of vanilla enchantments and gives the extra levels a visible
 * identity on the tooltip, without introducing a parallel enchanting system players have to learn first. See
 * {@code CLAUDE.md} for what is decided and what is still an open question.
 *
 * <p>The constructor's job is registration and nothing else. Anything that needs a live level belongs on an
 * event handler, not here: this runs during mod construction, before any registry is frozen and long before a
 * world exists.
 */
@Mod(AetherialEnchanting.MOD_ID)
public class AetherialEnchanting {
    public static final String MOD_ID = "aetherial";
    public static final Logger LOGGER = LogUtils.getLogger();

    public AetherialEnchanting(IEventBus modBus, ModContainer container) {
        AeRegistries.register(modBus);
        AeDataGeneration.register(modBus);
        modBus.addListener(aetherial.network.MagnetTogglePayload::register);
        modBus.addListener(aetherial.network.ProspectorRevealPayload::register);

        // Before the listeners, because a spec has to exist before the file on disk is read, and that read
        // happens during loading rather than on any bus this mod subscribes to. It is also the first use this
        // constructor has ever had for the ModContainer it was always handed.
        AeConfig.register(container);

        // The game bus, not the mod bus: a backlash happens to a player in a running world, so its listeners
        // belong to the game's lifecycle rather than to loading. Added explicitly rather than by annotation so
        // that this constructor stays the one place that says what the mod listens to.
        AeBacklashHandler.register(NeoForge.EVENT_BUS);
        // After the backlash handler, and that order is load-bearing rather than tidy: a swing that backlashed
        // cancels its BreakBlockEvent, and a cancelled event never reaches a listener registered later.
        AeUtilityHandler.register(NeoForge.EVENT_BUS);
        // Also after the backlash handler, for the same reason: a slipped Timber V must fell nothing.
        AeTimber.register(NeoForge.EVENT_BUS);
        AeSoulboundHandler.register(NeoForge.EVENT_BUS);

        // Section 9's own powers, on the same bus and for the same reason. Separate from the backlash
        // listeners because one is what these enchantments do and the other is what every enchantment does
        // when it turns -- and the four powers are the only enchantments that are both.
        // Pilfer consumes the primary hit before Echo or Arcing can change the victim with nested damage.
        AePilferHandler.register(NeoForge.EVENT_BUS);
        AeNativePowerHandler.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeFrostbite.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeLightningStrike.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeStonecrusherHandler.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeInsight.setRateSource(AeConfig::insightBonus);
        aetherial.enchant.AeInsight.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeShepherdBleeding.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeMagnet.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeProspector.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeSifting.register(NeoForge.EVENT_BUS);
        aetherial.enchant.AeStagger.register(NeoForge.EVENT_BUS);

        // Renewal. Its own listener rather than a branch inside one of the others: it is the only thing in
        // the mod that acts on a clock rather than on something the player did, so it shares no event with
        // anything already here.
        AeRenewalHandler.register(NeoForge.EVENT_BUS);
        AePhantomMantleWorkstations.register(NeoForge.EVENT_BUS);
        aetherial.rune.AeCarrierWorkstations.register(NeoForge.EVENT_BUS);
        aetherial.rune.AeRuneBooks.register(NeoForge.EVENT_BUS);
        aetherial.artifact.AeArtifactRewards.register(NeoForge.EVENT_BUS);
        aetherial.artifact.AeArtifactEncounters.register(NeoForge.EVENT_BUS);
        AeFragility.register(NeoForge.EVENT_BUS);
        AeSlipperyHands.register(NeoForge.EVENT_BUS);
        AeBurden.register(NeoForge.EVENT_BUS);
        AeOverreach.register(NeoForge.EVENT_BUS);
        AeDusk.register(NeoForge.EVENT_BUS);
        AeGrindstoneHandler.register(NeoForge.EVENT_BUS);
        AeAutoLoader.register(NeoForge.EVENT_BUS);
        AeIntegrityHandler.register(NeoForge.EVENT_BUS);

        // The farming enchantments act on a hoe's own use, which no backlash or native power listens to, so
        // their order against the handlers above does not matter.
        AeFurrow.register(NeoForge.EVENT_BUS);
        AeReplanter.register(NeoForge.EVENT_BUS);
        AeHarvester.register(NeoForge.EVENT_BUS);

        // Section 10's economy rather than section 9's enchantments, which is why it is its own line: this
        // listens to something no enchantment is involved in at all. Order does not matter here -- it neither
        // cancels an event nor reads one another listener writes.
        AeEssenceSources.register(NeoForge.EVENT_BUS);
        AeCaveEssence.register(NeoForge.EVENT_BUS);
        // Commands are registered here with the rest of the game-bus listeners so the constructor stays the
        // one honest answer to what this mod adds to a running game.
        NeoForge.EVENT_BUS.addListener(
            (net.neoforged.neoforge.event.RegisterCommandsEvent event) -> {
                AeEssenceCommand.register(event.getDispatcher());
                AeUnenchantCommand.register(event.getDispatcher(), event.getBuildContext());
            });

        // Both buses: the tests themselves are registered on the mod bus, and the seam one of them needs is a
        // game-bus listener. Neither does anything unless gametests are enabled for this namespace.
        AeGameTests.register(modBus, NeoForge.EVENT_BUS);

        LOGGER.info("Aetherial Enchanting loading");
    }

    /** Builds an {@link Identifier} in this mod's namespace. */
    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
