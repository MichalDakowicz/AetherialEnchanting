package aetherial.client;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;
import aetherial.AetherialEnchanting;
import aetherial.client.screen.AltarScreen;
import aetherial.client.screen.BookStorageScreen;
import aetherial.client.screen.RitualStorageScreen;
import aetherial.client.screen.ShelfScreen;
import aetherial.registry.AeEntities;
import aetherial.registry.AeBlockEntities;
import aetherial.registry.AeMenus;

/**
 * The client half of the mod's registration.
 *
 * <p>A separate {@code @Mod} class rather than a {@code Dist} check inside the main one: everything reachable
 * from here touches rendering classes a dedicated server does not have, and a class that merely <em>mentions</em>
 * one of those is enough to crash a server at load.
 */
@Mod(value = AetherialEnchanting.MOD_ID, dist = Dist.CLIENT)
public class AetherialEnchantingClient {
    public AetherialEnchantingClient(IEventBus modBus, ModContainer container) {
        modBus.addListener(AetherialEnchantingClient::onRegisterItemDecorations);
        modBus.addListener(AetherialEnchantingClient::onRegisterScreens);
        modBus.addListener(AetherialEnchantingClient::onRegisterRenderers);
        modBus.addListener(AetherialEnchantingClient::onRegisterGuiLayers);
        modBus.addListener(AetherialEnchantingClient::onRegisterParticles);

        // The game bus, not the mod bus: a tooltip is built while the game is running, not while it is loading.
        IntegrityTooltip.register(NeoForge.EVENT_BUS);
        PhantomMantleTooltip.register(NeoForge.EVENT_BUS);
        EnchantmentLookupKey.register(modBus);
        MagnetKey.register(modBus);
        ProspectorHighlights.register(modBus);
        FrostbiteLayer.register(modBus);
        GuidebookInput.register();
        VisionClientEffects.register(NeoForge.EVENT_BUS);
        AimAssistHighlights.register();
        LandmarkPreview.register();

        // The mod's config, reachable from the mods list rather than only by editing a file on a server. Worth
        // the line because the one key in it defaults to ON and changes what an item does: a server owner who
        // wants the older rule back has to be able to find the switch, and "there is a config, it is in a
        // folder" is how a feature ends up in a bug report instead. Registered here rather than in the main
        // class because ConfigurationScreen is a client class, and merely naming one crashes a server.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    private static void onRegisterParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(aetherial.registry.AeParticles.RITUAL_SPARK.get(),
            sprites -> new RitualMoteParticle.Provider(sprites, false));
        event.registerSpriteSet(aetherial.registry.AeParticles.RITUAL_GLYPH.get(),
            sprites -> new RitualMoteParticle.Provider(sprites, true));
    }

    /**
     * Puts the essence tank on the HUD, above every vanilla layer.
     *
     * <p>{@code registerAboveAll} rather than beside a particular vanilla layer: the tank sits in a corner
     * nothing else uses, so it has no layer to be ordered against, and being last means a resource pack that
     * reorders vanilla's own layers cannot bury it.
     */
    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(AetherialEnchanting.id("essence_tank"), new EssenceHud());
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, AetherialEnchanting.id("pullback_charge"),
            new PullbackHud());
    }

    /** Gives the essence mote something to be drawn as. Without this it exists and is invisible. */
    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AeEntities.ESSENCE_ORB.get(), EssenceOrbRenderer::new);
        event.registerEntityRenderer(AeEntities.THROWN_ESSENCE_BOTTLE.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(AeEntities.FROST_SHARD.get(), FrostShardRenderer::new);
        event.registerEntityRenderer(aetherial.artifact.AeArtifactEncounters.RELIC.get(),
            aetherial.artifact.client.AeRelicRenderer::new);
        event.registerBlockEntityRenderer(AeBlockEntities.PEDESTAL.get(), PedestalRenderer::new);
        event.registerBlockEntityRenderer(AeBlockEntities.ALTAR.get(), AltarItemRenderer::new);
        event.registerBlockEntityRenderer(AeBlockEntities.RUNE_INSCRIBER.get(), RuneInscriberRenderer::new);
        event.registerBlockEntityRenderer(AeBlockEntities.RITUAL_STORAGE.get(), RitualStorageRenderer::new);
    }

    /** Binds the altar's room surface and the shelf's local inventory to their screens. */
    private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(AeMenus.ALTAR.get(), AltarScreen::new);
        event.register(AeMenus.BOOK_STORAGE.get(), BookStorageScreen::new);
        event.register(AeMenus.RITUAL_STORAGE.get(), RitualStorageScreen::new);
        event.register(AeMenus.SHELF.get(), ShelfScreen::new);
        event.register(AeMenus.RUNE_INSCRIBER.get(), aetherial.client.screen.RuneScreen::new);
    }

    /**
     * Attaches the integrity bar to every item in the game.
     *
     * <p>This looks heavy-handed and is the honest shape of the problem: NeoForge's decorator API registers per
     * item, and integrity can land on <b>any</b> item, because the altar is not bound by {@code supported_items}
     * (section 39 of the workspace API notes). There is no set of items to narrow this to — a player can carry a
     * widened Protection on an elytra from this mod and an over-cap anything from the next one.
     *
     * <p>The cost is a map entry per item, looked up once per rendered slot by
     * {@code ItemDecoratorHandler#of}, and the decorator itself returns immediately for a stack with no pool.
     * The alternative — a mixin into the vanilla bar rendering — buys nothing here and costs a mixin.
     *
     * <p>The event fires after registries are frozen, so modded items are already present and get the bar too.
     */
    private static void onRegisterItemDecorations(RegisterItemDecorationsEvent event) {
        IntegrityBarDecorator decorator = new IntegrityBarDecorator();
        for (Item item : BuiltInRegistries.ITEM) {
            // Air is never rendered as a stack -- itemDecorations returns early on an empty one -- so an entry
            // for it would be a map entry nothing can ever reach.
            if (item != Items.AIR) {
                event.register(item, decorator);
            }
        }
    }
}
