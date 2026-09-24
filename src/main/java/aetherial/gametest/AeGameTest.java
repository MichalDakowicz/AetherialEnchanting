package aetherial.gametest;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.AetherialEnchanting;

/**
 * The mod's one kind of gametest: a named body of Java, run in a world by the gametest server.
 *
 * <p><b>Why this exists at all when the mod unit-tests everything it can.</b> The game-free classes cover the
 * arithmetic, and they are the right tool for it — but a mixin either binds to a vanilla method or it does
 * not, and a suppression either reaches the effect it is aimed at or it silently does not. Neither question
 * can be asked without a running server, and neither can be answered by reading the code. Claude has no
 * client, so the alternative to a gametest here is a test row handed back to the user, and a test row is not
 * a regression test.
 *
 * <p><b>Shaped after vanilla's {@code FunctionGameTestInstance}</b>, which names a body by key rather than
 * holding it: a {@link GameTestInstance} must be codec-serialisable so that a datapack can declare one, and a
 * lambda is not. The map below is this mod's equivalent of vanilla's test-function registry, minus the
 * datapack half it has no use for.
 *
 * <p><b>Every test runs in {@code minecraft:empty}</b>, the 1x1x1 all-air structure vanilla ships, with
 * padding for room. These tests are about entities hitting each other; none of them wants a build.
 */
public class AeGameTest extends GameTestInstance {
    public static final MapCodec<AeGameTest> CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(test -> test.name),
            // A lambda rather than GameTestInstance::info -- info() is protected, so it is reachable only
            // through a reference typed as this subclass.
            TestData.CODEC.forGetter((AeGameTest test) -> test.info())
        ).apply(i, AeGameTest::new));

    /** The empty 1x1x1 structure vanilla ships at {@code data/minecraft/structure/empty.nbt}. */
    private static final Identifier EMPTY_STRUCTURE = Identifier.withDefaultNamespace("empty");

    /** Room around that one block for two entities to stand in. Nothing here needs more. */
    private static final int PADDING = 4;

    /** Generous: every one of these tests does its work in a single tick and then succeeds. */
    private static final int MAX_TICKS = 100;

    private static final Map<String, Consumer<GameTestHelper>> BODIES = new HashMap<>();

    /**
     * One environment for the whole mod, registered on first use.
     *
     * <p>The environment is what the runner batches by, so giving each test its own would mean a batch of one
     * each and a world reset between every test. They all want the same empty world, so they share one.
     */
    private static Holder<TestEnvironmentDefinition<?>> environment;

    private final String name;

    public AeGameTest(String name, TestData<Holder<TestEnvironmentDefinition<?>>> info) {
        super(info);
        this.name = name;
    }

    /**
     * Files one test under its name and registers it with the game.
     *
     * <p>The body goes in the map before the instance is registered, because a test the runner can find and
     * this class cannot resolve fails at run time with a message about a missing key rather than about the
     * thing being tested.
     */
    public static void register(RegisterGameTestsEvent event, String name, Consumer<GameTestHelper> body) {
        register(event, name, MAX_TICKS, body);
    }

    /**
     * Files one test that needs longer than {@link #MAX_TICKS} to play out.
     *
     * <p>Section 3's rituals take seconds by design, and a staged inscription is most of the default budget on
     * its own — a case that watches one to its end and then looks at what it left needs room past that.
     */
    public static void register(RegisterGameTestsEvent event, String name, int maxTicks,
                                Consumer<GameTestHelper> body) {
        if (environment == null) {
            environment = event.registerEnvironment(AetherialEnchanting.id("default"));
        }

        BODIES.put(name, body);
        event.registerTest(AetherialEnchanting.id(name), new AeGameTest(name, new TestData<>(
            environment, EMPTY_STRUCTURE, maxTicks, 0, true, Rotation.NONE, false, 1, 1, false, PADDING)));
    }

    @Override
    public void run(GameTestHelper helper) {
        Consumer<GameTestHelper> body = BODIES.get(this.name);
        if (body == null) {
            throw new IllegalStateException("No body registered for aetherial gametest '" + this.name + "'");
        }
        body.accept(helper);
    }

    @Override
    public MapCodec<? extends GameTestInstance> codec() {
        return CODEC;
    }

    @Override
    protected MutableComponent typeDescription() {
        return Component.literal("Aetherial test");
    }

    /** The registry key of the codec above, so {@code AeRegistries} can file it without repeating the string. */
    public static ResourceKey<MapCodec<? extends GameTestInstance>> typeKey() {
        return ResourceKey.create(Registries.TEST_INSTANCE_TYPE, AetherialEnchanting.id("test"));
    }
}
