package aetherial.essence;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jspecify.annotations.Nullable;

import aetherial.registry.AeBlockTags;

/**
 * {@link CaveEssence} where it meets the game: the lush cave's plants and air, paid as motes.
 *
 * <p><b>Player-caused only</b>, like kills. A piston or an explosion breaking azaleas pays nothing, because
 * essence is something a player earns rather than something a base produces — section 10's accepted cost.
 *
 * <p><b>Picking berries is noticed a tick late, on purpose.</b> The right-click event fires <i>before</i> the vine
 * is used, and whether the use then happens depends on the hand, the item, sneaking and whatever any other mod
 * does in between — a listener that paid on the click would pay for picks that never happened. So a click on a
 * laden vine only notes the vine, and the next level tick pays if the berries are actually gone. The state is the
 * one witness nothing can argue with.
 *
 * <p><b>Breaking is heard at the lowest priority</b>, after the backlash handler, so a swing that slipped — and so
 * broke nothing — never pays.
 */
public final class AeCaveEssence {
    /** A laden vine a player just clicked, to be checked once the click has had its effect. */
    private record Pick(BlockPos pos, long noticedAt) {}

    private static final Map<ResourceKey<Level>, List<Pick>> PENDING = new HashMap<>();

    /** Null in production. The same seam {@code AeRitualDice} is; gametests hold it still. */
    private static volatile @Nullable DoubleSupplier held;

    private AeCaveEssence() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, AeCaveEssence::onBreak);
        gameBus.addListener(EventPriority.LOWEST, AeCaveEssence::onRightClick);
        gameBus.addListener(AeCaveEssence::onLevelTick);
        gameBus.addListener(AeCaveEssence::onPlayerTick);
    }

    /** Holds every roll here to one value, or releases them with null. <b>Gametests only.</b> */
    public static void hold(@Nullable DoubleSupplier rolls) {
        held = rolls;
    }

    /** What is being held, for a test restoring what it replaced. */
    public static @Nullable DoubleSupplier holding() {
        return held;
    }

    private static double roll(ServerLevel level) {
        DoubleSupplier fixed = held;
        return fixed != null ? fixed.getAsDouble() : level.getRandom().nextDouble();
    }

    private static void onBreak(BreakBlockEvent event) {
        if (event.isCanceled() || event.getPlayer() == null
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        BlockState state = event.getState();
        if (state.is(AeBlockTags.LUSH_ESSENCE) || CaveVines.hasGlowBerries(state)) {
            pay(level, event.getPos(), CaveEssence.forHarvest(roll(level)));
        }
    }

    private static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (CaveVines.hasGlowBerries(level.getBlockState(event.getPos()))) {
            notePick(level, event.getPos());
        }
    }

    /** A player clicked this laden vine; pay next tick if it was picked. Public for the gametest. */
    public static void notePick(ServerLevel level, BlockPos pos) {
        PENDING.computeIfAbsent(level.dimension(), ignored -> new ArrayList<>())
            .add(new Pick(pos.immutable(), level.getGameTime()));
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<Pick> picks = PENDING.get(level.dimension());
        if (picks == null || picks.isEmpty()) {
            return;
        }
        for (Iterator<Pick> it = picks.iterator(); it.hasNext();) {
            Pick pick = it.next();
            if (pick.noticedAt() >= level.getGameTime()) {
                continue;
            }
            it.remove();
            BlockState now = level.getBlockState(pick.pos());
            // Still a vine, and no berries left on it: the click picked them. Anything else -- the berries still
            // there, the vine broken, the chunk gone -- is a click that picked nothing, and pays nothing.
            if (now.hasProperty(BlockStateProperties.BERRIES) && !CaveVines.hasGlowBerries(now)) {
                pay(level, pick.pos(), CaveEssence.forHarvest(roll(level)));
            }
        }
    }

    /** The air of a lush cave, now and then. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || !(player.level() instanceof ServerLevel level)
                || !CaveEssence.isAmbientTick(level.getGameTime(), player.getId())) {
            return;
        }
        if (!level.getBiome(player.blockPosition()).is(Biomes.LUSH_CAVES)) {
            return;
        }
        int points = CaveEssence.forAmbient(roll(level), roll(level));
        if (points <= 0) {
            return;
        }

        // Somewhere in the open air around them, never in their face and never inside a wall: a mote that
        // appears inside stone is one nobody will ever collect, and one that appears on top of them is not
        // "drifting in the air", it is being handed over.
        double angle = roll(level) * Math.PI * 2;
        double distance = CaveEssence.AMBIENT_MIN_DISTANCE
            + roll(level) * (CaveEssence.AMBIENT_RADIUS - CaveEssence.AMBIENT_MIN_DISTANCE);
        Vec3 at = player.position().add(Math.cos(angle) * distance, 1.0 + roll(level) * 1.5,
            Math.sin(angle) * distance);
        if (level.getBlockState(BlockPos.containing(at)).isAir()) {
            EssenceOrb.award(level, at, points);
        }
    }

    private static void pay(ServerLevel level, BlockPos pos, int points) {
        if (points > 0) {
            EssenceOrb.award(level, Vec3.atCenterOf(pos), points);
        }
    }
}
