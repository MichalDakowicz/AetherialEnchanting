package aetherial.registry;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import aetherial.AetherialEnchanting;
import aetherial.essence.Essence;
import aetherial.enchant.AimAssistLock;
import aetherial.enchant.AirbornRules;
import aetherial.enchant.AeRocketeer;
import net.minecraft.world.item.ItemStack;
import aetherial.enchant.DuskCycle;
import aetherial.enchant.RecallState;
import aetherial.enchant.RicochetState;
import aetherial.enchant.RocketeerPresses;
import aetherial.enchant.SuspendRules;

/**
 * State attached to entities rather than to items or blocks.
 *
 * <p>Distinct from {@link AeDataComponents}, which is state one item stack carries, and from
 * {@link AeDataRegistries}, which is a rule that applies to all of them. Essence is the person's bank;
 * Cinderline's marker belongs to a short-lived fishing bobber.
 */
public final class AeAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, AetherialEnchanting.MOD_ID);

    /** Every tracking viewer needs the same frost clock; unsaved combat state cannot survive unloading. */
    public static final Supplier<AttachmentType<aetherial.enchant.FrostbiteVisual>> FROSTBITE_VISUAL =
        ATTACHMENTS.register("frostbite_visual", () -> AttachmentType.builder(() ->
            aetherial.enchant.FrostbiteVisual.EMPTY)
            .sync((holder, viewer) -> viewer.connection != null, StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, aetherial.enchant.FrostbiteVisual::startedAt,
                ByteBufCodecs.VAR_LONG, aetherial.enchant.FrostbiteVisual::slowUntil,
                ByteBufCodecs.VAR_LONG, aetherial.enchant.FrostbiteVisual::freezeUntil,
                aetherial.enchant.FrostbiteVisual::new)).build());

    /** A player's input preference survives reconnect and death, even when the leggings are replaced. */
    public static final Supplier<AttachmentType<Boolean>> MAGNET_ENABLED = ATTACHMENTS.register(
        "magnet_enabled", () -> AttachmentType.builder(() -> true)
            .serialize(Codec.BOOL.fieldOf("enabled")).copyOnDeath().build());

    /** Both sides predict takeoff; only the server retains the reserved physical rocket. Never saved or synced. */
    public static final Supplier<AttachmentType<AeRocketeer.Takeoff>> ROCKETEER_TAKEOFF =
        ATTACHMENTS.register("rocketeer_takeoff", () -> AttachmentType.builder(() ->
            new AeRocketeer.Takeoff(0, 0, 0, ItemStack.EMPTY)).build());

    /** Input gesture only: both sides track it locally; reconnecting cannot retain half a double tap. */
    public static final Supplier<AttachmentType<RocketeerPresses.State>> ROCKETEER_PRESSES =
        ATTACHMENTS.register("rocketeer_presses", () -> AttachmentType.builder(() ->
            RocketeerPresses.State.IDLE).build());

    /** Owner prediction follows one bounded lift target; mock players do not have a packet connection. */
    public static final Supplier<AttachmentType<AeRocketeer.HoverLift>> ROCKETEER_HOVER_LIFT =
        ATTACHMENTS.register("rocketeer_hover_lift", () -> AttachmentType.builder(() ->
            new AeRocketeer.HoverLift(0, 0))
            .sync((holder, to) -> holder == to && to.connection != null, StreamCodec.composite(
                ByteBufCodecs.DOUBLE, AeRocketeer.HoverLift::targetY,
                ByteBufCodecs.VAR_LONG, AeRocketeer.HoverLift::expiresAt, AeRocketeer.HoverLift::new))
            .build());

    // Transient, owner-only authority for predicted movement. A mock player's null connection must never
    // receive a packet; production players receive transitions, including failed backlash activations.
    public static final Supplier<AttachmentType<AirbornRules.State>> AIRBORN = ATTACHMENTS.register(
        "airborn", () -> AttachmentType.builder(() -> AirbornRules.State.IDLE)
            .sync((holder, to) -> holder == to && to.connection != null, StreamCodec.composite(
                ByteBufCodecs.VAR_LONG, AirbornRules.State::until,
                ByteBufCodecs.VAR_LONG, AirbornRules.State::readyAt,
                ByteBufCodecs.BOOL, AirbornRules.State::crouched,
                AirbornRules.State::new))
            .build());

    /**
     * <b>26.2 note:</b> {@code AttachmentType.Builder.serialize} takes a {@link MapCodec}, not a {@code Codec}.
     * Every 1.21-era example passes a plain {@code Codec} and no longer compiles. Kept here rather than on
     * {@link Essence} for the reason that record's javadoc gives: the unit tests run without
     * {@code com.mojang.serialization} on the classpath, so a codec field there would make the arithmetic
     * untestable.
     *
     * <p>Non-negative rather than merely an int, so a save edited by hand is rejected at load with a message
     * rather than silently clamped somewhere further along.
     */
    private static final MapCodec<Essence> ESSENCE_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(ExtraCodecs.NON_NEGATIVE_INT.fieldOf("amount").forGetter(Essence::amount))
            .apply(i, Essence::new)
    );

    /** One var-int. Typed on {@link ByteBuf} rather than the registry-aware buffer, because the field needs neither. */
    private static final StreamCodec<ByteBuf, Essence> ESSENCE_STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, Essence::amount, Essence::new);

    /**
     * Section 10 — the player's essence bank.
     *
     * <p><b>On the player, not on the altar</b>, and that is section 10's own resolution rather than an
     * implementation preference. Essence is collectable from world one and the altar's GUI is only where it is
     * <i>viewed and spent</i>; a pool an altar held could not be banked before the first altar existed, and
     * could be lost to one that was broken, griefed or forgotten. See {@code AeEssence} for the reading half.
     *
     * <p><b>Deliberately not {@code copyOnDeath}</b>, and that is a reversal worth recording. It was
     * {@code copyOnDeath} when essence was a hidden balance: losing banked labour to a creeper read as a
     * strange tax, since essence cannot be piped, shared or automated and can only be rebuilt by doing the work
     * again. Essence is now a <b>second experience bar</b> (settled 2026-09-21), and a bar that death cannot
     * touch is not a bar worth protecting — so the default became "lose it" and the exceptions became
     * explicit. {@code AeEssenceSources.onClone} is where they are, and they are vanilla's own: returning from
     * the End, and {@code keepInventory}.
     *
     * <p><b>Synced only to its owner</b>, which is the part worth reading twice. The one-argument
     * {@code sync(StreamCodec)} sends to every client that receives the holding object, and for a player
     * attachment that means every other player who has your entity in view — so the plain overload would
     * broadcast one player's private balance across the server for nothing. The predicate overload narrows it
     * to the holder themselves. {@code setData} then re-syncs on every write with no payload, handler or
     * cadence of this mod's own, which is why the altar's essence figure is live where its structure survey is
     * a snapshot.
     */
    public static final Supplier<AttachmentType<Essence>> ESSENCE = ATTACHMENTS.register(
        "essence",
        () -> AttachmentType.builder(() -> Essence.EMPTY)
            .serialize(ESSENCE_CODEC)
            // No copyOnDeath -- see above. Death is handled explicitly so that it can scatter part of the bank
            // before the rest is lost, which a blanket copy could not express either way.
            .sync((holder, to) -> holder == to, ESSENCE_STREAM_CODEC)
            .build());

    /**
     * A fishing hook has no casting-stack field. Sync this short-lived marker so client and server both
     * treat a Cinderline bobber as floating in lava; vanilla synced entity data rejects foreign additions.
     */
    public static final Supplier<AttachmentType<Boolean>> CINDERLINE_HOOK = ATTACHMENTS.register(
        "cinderline_hook", () -> AttachmentType.builder(() -> false)
            .sync(ByteBufCodecs.BOOL)
            .build());

    /** Cast-time level, shared with clients so hooked players see their own stronger reel impulse. */
    public static final Supplier<AttachmentType<Integer>> WRANGLER_LEVEL = ATTACHMENTS.register(
        "wrangler_level", () -> AttachmentType.builder(() -> 0)
            .sync(ByteBufCodecs.VAR_INT)
            .build());

    /** Lets the client keep the remaining hook selected when the primary is reeled first. */
    public static final Supplier<AttachmentType<Boolean>> DOUBLE_HOOK_SECONDARY = ATTACHMENTS.register(
        "double_hook_secondary", () -> AttachmentType.builder(() -> false)
            .sync(ByteBufCodecs.BOOL)
            .build());

    private static final MapCodec<AimAssistLock> AIM_ASSIST_LOCK_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(
            UUIDUtil.CODEC.fieldOf("target").forGetter(AimAssistLock::target),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("level").forGetter(AimAssistLock::level),
            Codec.BOOL.optionalFieldOf("coasting", false).forGetter(AimAssistLock::coasting)
        ).apply(i, (target, level, coasting) -> new AimAssistLock(target, -1, level, coasting)));

    private static final StreamCodec<ByteBuf, AimAssistLock> AIM_ASSIST_LOCK_STREAM_CODEC =
        StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, AimAssistLock::target,
            ByteBufCodecs.VAR_INT, AimAssistLock::targetId,
            ByteBufCodecs.VAR_INT, AimAssistLock::level,
            ByteBufCodecs.BOOL, AimAssistLock::coasting,
            AimAssistLock::new);

    /** Only the shooter needs the arrow's lock to keep its target outlined until impact. */
    public static final Supplier<AttachmentType<AimAssistLock>> AIM_ASSIST_LOCK = ATTACHMENTS.register(
        "aim_assist_lock", () -> AttachmentType.builder(() -> AimAssistLock.EMPTY)
            .serialize(AIM_ASSIST_LOCK_CODEC)
            .sync((holder, to) -> holder instanceof AbstractArrow arrow && arrow.getOwner() == to,
                AIM_ASSIST_LOCK_STREAM_CODEC)
            .build());

    /** Fired weapon is server-only, so every viewer needs this saved flag for matching water flight and bubbles. */
    public static final Supplier<AttachmentType<Boolean>> BUBBLESTREAM_ARROW = ATTACHMENTS.register(
        "bubblestream_arrow", () -> AttachmentType.builder(() -> false)
            .serialize(Codec.BOOL.fieldOf("enabled"))
            .sync(ByteBufCodecs.BOOL)
            .build());

    private static final MapCodec<RecallState> RECALL_STATE_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("level").forGetter(RecallState::level),
            Codec.BOOL.fieldOf("hit_living").forGetter(RecallState::hitLiving),
            Codec.BOOL.fieldOf("attempted").forGetter(RecallState::attempted)
        ).apply(i, RecallState::new));

    public static final Supplier<AttachmentType<RecallState>> RECALL_STATE = ATTACHMENTS.register(
        "recall_state", () -> AttachmentType.builder(() -> new RecallState(1, false, false))
            .serialize(RECALL_STATE_CODEC)
            .build());

    private static final MapCodec<RicochetState> RICOCHET_STATE_CODEC = RecordCodecBuilder.mapCodec(
        i -> i.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("level").forGetter(RicochetState::level),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("remaining").forGetter(RicochetState::remaining),
            UUIDUtil.CODEC.optionalFieldOf("weapon_id").forGetter(RicochetState::weaponId)
        ).apply(i, RicochetState::new));

    public static final Supplier<AttachmentType<RicochetState>> RICOCHET_STATE = ATTACHMENTS.register(
        "ricochet_state", () -> AttachmentType.builder(() -> new RicochetState(1, 0))
            .serialize(RICOCHET_STATE_CODEC)
            .build());

    /**
     * Suspend's memory between one movement tick and the next: whether a level II draw was holding the cap, and
     * how much of the grace after it is left.
     *
     * <p><b>Transient on purpose</b> — no serializer and no sync. It lives at most a second past a draw, so there
     * is nothing worth saving across a reload, and each side derives it from its own use-item state and its own
     * view of the body every tick; a synced copy would be the server's opinion of a fall the client is
     * simulating. Being unsynced also keeps it safe on a gametest mock {@code ServerPlayer}, whose null connection
     * a synced write would reach. Removed again once idle, so an ordinary player carries none.
     */
    public static final Supplier<AttachmentType<SuspendRules.State>> SUSPEND = ATTACHMENTS.register(
        "suspend", () -> AttachmentType.builder(() -> SuspendRules.State.IDLE).build());

    private AeAttachments() {}

    /** Transient held-time counter; death and reconnect start a new stretch of holding. */
    public static final Supplier<AttachmentType<Integer>> BURDEN_TICKS = ATTACHMENTS.register(
        "burden_ticks", () -> AttachmentType.builder(() -> 0).build());

    /** Stack identities only live while equipped; no save, sync or death copy can revive an old countdown. */
    public static final Supplier<AttachmentType<DuskCycle.Equipped>> DUSK_TIMING = ATTACHMENTS.register(
        "dusk_timing", () -> AttachmentType.builder(DuskCycle.Equipped::new).build());

    public static final Supplier<AttachmentType<Boolean>> RISEN_RETURNED = ATTACHMENTS.register(
        "risen_returned", () -> AttachmentType.builder(() -> false)
            .serialize(Codec.BOOL.fieldOf("returned")).build());

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
