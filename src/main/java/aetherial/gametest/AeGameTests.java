package aetherial.gametest;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestInstance;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import aetherial.AetherialEnchanting;

/**
 * The one place the mod's gametests meet the game, mirroring {@code AeRegistries} for the ordinary registries.
 *
 * <p>{@link RegisterGameTestsEvent} is only fired when gametests are enabled for this namespace — the
 * {@code gameTestServer} run and the dev client and server, which set {@code neoforge.enabledGameTestNamespaces}
 * — so nothing below costs a player anything. The seam is added unconditionally because it has to exist before
 * the event that would use it, and it is a null check per incoming hit when no test is running.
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
        NativePowerTests.registerSeam(gameBus);
    }

    private static void onRegisterTests(RegisterGameTestsEvent event) {
        ThornsBacklashTests.register(event);
        NativePowerTests.register(event);
        AltarSurveyTests.register(event);
        AltarMenuTests.register(event);
        UtilityPowerTests.register(event);
        LibraryStorageTests.register(event);
        LibraryRoomTests.register(event);
        EssenceBankTests.register(event);
    }
}
