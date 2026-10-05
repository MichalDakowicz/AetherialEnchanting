package aetherial.gametest;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestInstance;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.server.loading.ServerModLoader;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeBacklashDice;
import aetherial.essence.AeCaveEssence;
import aetherial.ritual.AeRitualDice;

/**
 * The one place the mod's gametests meet the game, mirroring {@code AeRegistries} for the ordinary registries.
 *
 * <p><b>{@link RegisterGameTestsEvent} fires in every dev run, not only under {@code runGameTestServer}</b> —
 * an earlier version of this paragraph said otherwise and it was wrong in a way that hung the dev client. See
 * {@link #onRegisterTests}, which carries the whole of it and the guard that fixes it. Nothing below costs a
 * player anything: in production the event never fires at all.
 *
 * <p>The seam is added unconditionally because it has to exist before the event that would use it, and it is a
 * null check per incoming hit when no test is running.
 */
public final class AeGameTests {
    /**
     * The codec for {@link AeGameTest}, which every {@code GameTestInstance} must file whether or not anything
     * serialises it — {@code GameTestInstance.DIRECT_CODEC} dispatches through this registry, so an instance
     * whose codec is absent is one the game cannot describe.
     */
    private static final DeferredRegister<MapCodec<? extends GameTestInstance>> TEST_INSTANCE_TYPES =
        DeferredRegister.create(Registries.TEST_INSTANCE_TYPE, AetherialEnchanting.MOD_ID);

    static {
        TEST_INSTANCE_TYPES.register("test", () -> AeGameTest.CODEC);
    }

    private AeGameTests() {}

    public static void register(IEventBus modBus, IEventBus gameBus) {
        TEST_INSTANCE_TYPES.register(modBus);
        modBus.addListener(AeGameTests::onRegisterTests);
        ThornsBacklashTests.registerSeam(gameBus);
    }

    /**
     * Files every test — <b>but only on the gametest server</b>, and that guard is a bug fix rather than an
     * optimisation.
     *
     * <p>{@link RegisterGameTestsEvent} does not fire only under {@code runGameTestServer}, which is what the
     * class javadoc above used to assume. NeoForge gates it on
     * {@code GameTestHooks.isGametestEnabled()}, which is
     *
     * <pre>{@code !FMLEnvironment.isProduction() && (SharedConstants.IS_RUNNING_IN_IDE || ...)}</pre>
     *
     * so it fires in <b>every dev run</b>, the dev client included, whatever
     * {@code neoforge.enabledGameTestNamespaces} is set to — that property selects which tests <i>run</i>, not
     * whether the registries are filled.
     *
     * <p>Filling them in a client is fatal, in the worst possible shape. Registering a test writes into
     * {@code minecraft:test_instance}, which <b>is network-synchronised</b>, while the
     * {@code minecraft:test_environment} each instance points at <b>is not</b> — so packing the registries for
     * the joining client throws:
     *
     * <pre>
     * Failed to serialize ResourceKey[minecraft:test_instance / aetherial:...]:
     *   Element Reference{ResourceKey[minecraft:test_environment / aetherial:default]=AllOf[definitions=[]]}
     *   is not valid in current registry set
     * </pre>
     *
     * <p>The packet handler <b>suppresses</b> that, so nothing crashes: the configuration phase simply never
     * completes and the client sits on "Loading terrain…" for ever. A hang whose only trace is a swallowed
     * error is why this is written out at length rather than fixed in silence.
     *
     * <p><b>This has been true since gametests were added</b>, and was missed because the live-client checks
     * recorded in {@code CLAUDE.md} were made through {@code deployJar} into a launcher profile — where
     * {@code FMLEnvironment.isProduction()} is true, so none of this registers and the client works.
     *
     * <p>The cost is that {@code /test run} cannot be used in the dev client. That is the right trade:
     * {@code runGameTestServer} is headless and takes fifteen seconds, and a dev client that cannot load a
     * world is worth nothing at all. Fixing it the other way — making the environment registry synchronise — is
     * not this mod's to fix.
     */
    private static void onRegisterTests(RegisterGameTestsEvent event) {
        if (!ServerModLoader.isGameTestServer()) {
            return;
        }

        // Held before a single test is filed, and the placement is the point: the backlash hangs off events
        // the runner starts firing as soon as the first case runs, so there is no later hook to do it from.
        // Almost every case here swings, mines or wears something dangerous -- section 9's enchantments
        // backlash from level one -- so without this the mod's own coin flip runs inside cases about
        // something else entirely, cancelling the very event they assert on. That is not hypothetical; it is
        // the intermittent, never-reproducible failure written up in AeBacklashDice. BacklashRollTests is
        // where the coin is forced on purpose, and it is the only place that should touch this.
        AeBacklashDice.hold(AeBacklashDice.NEVER);

        // The same move for section 5's ritual coin, and held the opposite way round for the same reason. A
        // case about an over-cap level moving to a shelf is about the move, and a live roll would make it fail
        // one run in eight with nothing to point at. OverCapRitualTests is where the coin is forced on purpose,
        // and it is the only place that should touch this.
        AeRitualDice.hold(AeRitualDice.NEVER_FAILS);

        // And the lush caves' essence, held to never pay, for the same reason: a case that breaks an azalea for
        // some other purpose must not find motes it did not ask for. LushCaveEssenceTests holds it to pay.
        AeCaveEssence.hold(() -> 1.0);

        ThornsBacklashTests.register(event);
        NativePowerTests.register(event);
        VisionTests.register(event);
        LongreachTests.register(event);
        ClimberTests.register(event);
        AirbornTests.register(event);
        WindbreakerTests.register(event);
        MountedFrostWalkerTests.register(event);
        EmberwalkTests.register(event);
        TamedFlameTests.register(event);
        PowderstepTests.register(event);
        LightfootTests.register(event);
        FrostbiteTests.register(event);
        FrostShardTests.register(event);
        StoredItemDropsTests.register(event);
        LightningStrikeTests.register(event);
        StonecrusherTests.register(event);
        InsightTests.register(event);
        StableFootingTests.register(event);
        SilentStepTests.register(event);
        CuratorTests.register(event);
        ShepherdTests.register(event);
        ClearstrikeTests.register(event);
        QuickstripperTests.register(event);
        MagnetTests.register(event);
        ProspectorTests.register(event);
        SiftingTests.register(event);
        FireAspectSpreadTests.register(event);
        StaggerTests.register(event);
        RocketeerTests.register(event);
        FragilityTests.register(event);
        SlipperyHandsTests.register(event);
        RisenTests.register(event);
        VolatilityTests.register(event);
        BurdenTests.register(event);
        OverreachTests.register(event);
        DuskTests.register(event);
        CurseDefinitionTests.register(event);
        PullbackTests.register(event);
        AimAssistTests.register(event);
        BubblestreamTests.register(event);
        AutoLoaderTests.register(event);
        CinderlineTests.register(event);
        WranglerTests.register(event);
        DoubleHookTests.register(event);
        AltarSurveyTests.register(event);
        AltarMenuTests.register(event);
        UtilityPowerTests.register(event);
        LibraryStorageTests.register(event);
        LibraryRoomTests.register(event);
        EssenceBankTests.register(event);
        EssenceOrbTests.register(event);
        EssenceBottleTests.register(event);
        BacklashRollTests.register(event);
        EfficiencyFeedbackTests.register(event);
        RenewalTests.register(event);
        GroundingTests.register(event);
        ExtractionTests.register(event);
        OverCapRitualTests.register(event);
        CurseRemovalTests.register(event);
        GrindstoneXpTests.register(event);
        EnchantCommandTests.register(event);
        UnenchantCommandTests.register(event);
        IntegrityGrantTests.register(event);
        EnchantmentInspectionTests.register(event);
        InscriptionTests.register(event);
        RitualStorageTests.register(event);
        RitualBlockVisualTests.register(event);
        BookStorageTests.register(event);
        RitualStorageInventoryTests.register(event);
        StorageMenuTests.register(event);
        StorageCapabilityTests.register(event);
        LushCaveEssenceTests.register(event);
        RitualStagingTests.register(event);
        EnchantmentParticleTests.register(event);
        CreativeAltarTests.register(event);
        SealStripTests.register(event);
        EnchantingTabTests.register(event);
        RecallTests.register(event);
        FurrowTests.register(event);
        ReplanterTests.register(event);
        HarvesterTests.register(event);
        TimberTests.register(event);
        PearlshotTests.register(event);
        RicochetTests.register(event);
        LandmarkTests.register(event);
        SuspendTests.register(event);
        ReviewedEnchantmentProfileTests.register(event);
        RuneGameTests.register(event);
        RuneRitualTests.register(event);
        RuneCarrierTests.register(event);
        aetherial.artifact.ArtifactGameTests.register(event);
    }
}
