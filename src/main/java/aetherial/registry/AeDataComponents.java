package aetherial.registry;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;
import aetherial.integrity.Integrity;
import aetherial.enchant.AutoLoaderState;

/**
 * The mod's item data components.
 *
 * <p>Distinct from {@link AeDataRegistries}: a data component is state carried by one item stack, where a
 * datapack registry is a rule that applies to all of them. Integrity is per-item by necessity — two swords with
 * the same enchantments have separate pools.
 */
public final class AeDataComponents {
    public static final DeferredRegister.DataComponents DATA_COMPONENTS =
        DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, AetherialEnchanting.MOD_ID);

    /**
     * The codecs live here rather than on {@link Integrity} because that record has to stay loadable without
     * the game on the classpath — the unit tests run without it, and a {@code Codec} field would drag in
     * {@code com.mojang.serialization} at class initialisation. This class is the only consumer anyway.
     *
     * <p>{@code max} is positive rather than merely non-negative: a stack carrying a pool of zero is a pool
     * nothing can ever be put into, which is not a state the altar can produce and not one worth loading.
     */
    private static final Codec<Integrity> INTEGRITY_CODEC = RecordCodecBuilder.create(
        i -> i.group(
                ExtraCodecs.NON_NEGATIVE_INT.fieldOf("current").forGetter(Integrity::current),
                ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(Integrity::max)
            )
            .apply(i, Integrity::new)
    );

    /** Two var-ints. Typed on {@link ByteBuf} rather than the registry-aware buffer, because neither field needs one. */
    private static final StreamCodec<ByteBuf, Integrity> INTEGRITY_STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, Integrity::current,
        ByteBufCodecs.VAR_INT, Integrity::max,
        Integrity::new
    );

    /**
     * Section 8 — the second pool, spent by backlash and refilled only at the altar.
     *
     * <p><b>Network-synchronised, and that is not optional here.</b> The bar under the durability bar and the
     * figure on the tooltip are both drawn client-side every frame an inventory is open; a client that had to
     * ask the server would draw a blank bar on the frame that matters, and a client that guessed would tell the
     * player an item is safer than it is.
     *
     * <p><b>Absence is meaningful.</b> An item with no component has no pool at all, which is what every
     * ordinary item in the world is — not a full pool, and not an empty one. Anything reading integrity has to
     * distinguish those three, so nothing here supplies a default value; see {@code AeIntegrity}.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integrity>> INTEGRITY =
        DATA_COMPONENTS.registerComponentType("integrity", builder -> builder
            .persistent(INTEGRITY_CODEC)
            .networkSynchronized(INTEGRITY_STREAM_CODEC));

    /** Persistent identity of a firing weapon while a Ricochet projectile may still be in flight. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<UUID>> RICOCHET_WEAPON_ID =
        DATA_COMPONENTS.registerComponentType("ricochet_weapon_id", builder -> builder
            .persistent(UUIDUtil.CODEC));

    /**
     * Section 7 — the damage an item was carrying when Unbreaking X sealed it, so extraction can hand it back.
     *
     * <p><b>Its presence is the mod's signature on the vanilla {@code unbreakable} component</b>, and that is
     * the load-bearing part rather than the number. An item may already be unbreakable for reasons that have
     * nothing to do with this mod — an operator gave it out that way, another mod made it so — and stripping
     * that on extraction would destroy a property the altar never granted. Only a stack carrying this component
     * had its {@code unbreakable} written here, so only that stack has it taken away again.
     *
     * <p>A bare int rather than a record, because there is exactly one number and a record would invite a
     * second field to be added to it without anyone asking whether extraction should restore that too.
     *
     * <p><b>Not network-synchronised.</b> Nothing client-side draws it: while the seal is on, the item is
     * unbreakable and has no damage to show, and the moment extraction removes it the restored damage arrives
     * as the ordinary vanilla {@code damage} component, which syncs itself. Syncing it anyway would put a
     * number on the client that nothing is allowed to render.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> SEALED_DAMAGE =
        DATA_COMPONENTS.registerComponentType("sealed_damage", builder -> builder
            .persistent(ExtraCodecs.NON_NEGATIVE_INT));

    /**
     * Section 9 — the game time at which a piece of Stasis armour may save its wearer again.
     *
     * <p>Stasis is paid for twice, at the user's asking: integrity for the save itself, and a wait before the
     * next one. The pool alone would turn a full pool into a short spell of immortality rather than a number
     * of second chances spread through a fight.
     *
     * <p><b>On the stack rather than on the player.</b> Two pieces of Stasis armour are two independent
     * second chances, and a cooldown held by the player would silently merge them — which would make the
     * second piece worth nothing and give no sign of it. {@code Player.getCooldowns()} was the other
     * candidate and has the same flaw, plus it is keyed for held items and draws an overlay nothing wearing
     * armour would ever show.
     *
     * <p><b>Not network-synchronised.</b> Nothing client-side reads it yet. The lookup screen of section 9
     * will want to, and that is the moment to add a stream codec rather than now.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STASIS_READY_AT =
        DATA_COMPONENTS.registerComponentType("stasis_ready_at", builder -> builder
            .persistent(Codec.LONG));

    /**
     * The world-game-time expiry of Vision's incoming-damage blackout.
     *
     * <p>It stays on the helmet rather than the player because the consequence belongs to the piece that
     * backlashed and its visual state must travel with that piece to the client. {@link aetherial.enchant.VisionSight}
     * bounds the timestamp when read, so an old value cannot turn into an effect again if the item enters a world
     * with an earlier clock.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> VISION_BLACKOUT_UNTIL =
        DATA_COMPONENTS.registerComponentType("vision_blackout_until", builder -> builder
            .persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG));

    /** The consumed elytra's wear, kept independently from chestplate damage and carried by transport books. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PHANTOM_GLIDER_WEAR =
        DATA_COMPONENTS.registerComponentType("phantom_glider_wear", builder -> builder
            .persistent(ExtraCodecs.NON_NEGATIVE_INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT));

    /**
     * Section 6 — the curses that are locked onto this item and that no further ritual will ever remove.
     *
     * <p>The harshest outcome anywhere in the mod, and the section says so deliberately: a curse should be
     * something a player is genuinely afraid of rather than a chore with a known price. This is where that
     * outcome is written down, because it has to survive the world being saved — a lock the game forgot on
     * reload would be a punishment with a workaround, which is worse than none at all.
     *
     * <p><b>A list of enchantment ids rather than a marker.</b> An item can carry several curses and each is
     * pulled by its own ritual, so locking one must not lock the rest; a bare flag would make the first bad
     * roll condemn every curse on the item, which is several times the punishment the section describes.
     *
     * <p><b>Ids as strings, matching {@code LibraryEntry}</b>, and for the same reason it gives: an id is the
     * one key both logical sides can compute without agreeing on anything first, and an enchantment whose
     * registry entry has gone away — a datapack removed between sessions — must not make the component fail to
     * load. A locked curse whose enchantment no longer exists is harmless; a stack that would not decode is not.
     *
     * <p><b>Network-synchronised.</b> The altar's screen has to refuse a locked curse by name on the client
     * that is looking at it, and a client that could not see the lock would draw a purge button for a ritual
     * the server will always refuse.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<List<String>>> LOCKED_CURSES =
        DATA_COMPONENTS.registerComponentType("locked_curses", builder -> builder
            .persistent(Codec.STRING.listOf())
            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())));

    private static final Codec<AutoLoaderState> AUTOLOADER_STATE_CODEC = RecordCodecBuilder.create(
        i -> i.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("ticks_remaining").forGetter(AutoLoaderState::ticksRemaining),
            ExtraCodecs.POSITIVE_INT.fieldOf("stage").forGetter(AutoLoaderState::stage)
        ).apply(i, AutoLoaderState::new));

    /**
     * State follows the exact crossbow stack through inventory moves and world saves.
     *
     * <p><b>Flagged {@code ignoreSwapAnimation}, because the countdown rewrites it every server tick.</b> A component
     * with no stream codec of its own is still sent to the client: the builder falls back to one derived from the
     * codec. The hand renderer keeps a held item in place only while the new stack matches the old one ignoring
     * components that carry this flag, and NeoForge's default re-equip test is plain stack identity, so without it
     * the held crossbow would drop out of view on every tick of a passive reload — worst while the player was
     * charging it by hand. That symptom is read from the client code, not seen. Vanilla flags {@code damage} for
     * the same reason.
     *
     * <p>Storing a deadline instead of a per-tick countdown would stop the writes altogether, and lost for being the
     * larger change: level I's countdown pauses while the crossbow is not held and level II's counts only while it
     * is in the player's inventory, and a deadline in game time keeps running through both.
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<AutoLoaderState>> AUTOLOADER_STATE =
        DATA_COMPONENTS.registerComponentType("autoloader_state", builder -> builder
            .persistent(AUTOLOADER_STATE_CODEC)
            .ignoreSwapAnimation());

    private AeDataComponents() {}
}
