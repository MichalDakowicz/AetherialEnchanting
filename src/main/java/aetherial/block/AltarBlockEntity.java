package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import aetherial.registry.AeBlockEntities;
import aetherial.structure.AltarScan;
import aetherial.structure.RoomSurvey;
import aetherial.structure.SurveyCache;

/**
 * What the altar knows about the room around it.
 *
 * <p>This is the thing section 2 said was missing. {@link AltarScan} has been able to survey a room since it
 * was written and has had no caller, because the spec requires the aggregate to be <b>cached</b> and there was
 * nowhere to keep a cache — a block entity is that somewhere, and it is the reason this class exists at all
 * rather than the scan simply being called from wherever it is wanted.
 *
 * <p><b>It does not tick, and that is the rule this class is here to enforce.</b> {@code AltarScan}'s javadoc
 * has warned since it was written that a caller running it from a tick handler is the one way the structure
 * goes wrong quietly — thousands of block reads with a line walk behind each, twenty times a second, for a
 * number nobody asked for. Registering a ticker here would be exactly that mistake with a nicer shape. The
 * survey is computed when something asks and not otherwise, which is what {@link SurveyCache} is for.
 *
 * <p><b>Nothing is saved.</b> A survey is derived entirely from blocks that are themselves saved, so persisting
 * it would be persisting a cache — and a cache restored from disk is a cache that can be wrong on load, which
 * is the worst moment for it. There is deliberately no {@code loadAdditional} or {@code saveAdditional} here;
 * when the altar acquires state a player authored, that is when it acquires them.
 *
 * <p><b>Server side.</b> {@link #survey} takes a {@link ServerLevel} rather than a {@code Level} so that a
 * client-side call is a compile error. The client will need the numbers for section 2's in-world tethers, but
 * it will need them <i>sent</i> to it — a client that scanned for itself would disagree with the server about
 * a room whenever a chunk on the edge of the radius had not arrived.
 */
public class AltarBlockEntity extends BlockEntity {
    private final SurveyCache<RoomSurvey> survey = new SurveyCache<>();

    public AltarBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.ALTAR.get(), pos, state);
    }

    /**
     * The room around this altar, scanned if the cached answer has gone off.
     *
     * <p>The cost is paid by whoever asks, and the cache is what keeps that from mattering — see
     * {@link SurveyCache} for why staleness is bounded by time rather than only by an invalidation signal.
     */
    public RoomSurvey survey(ServerLevel level) {
        return this.survey.get(level.getGameTime(), () -> AltarScan.survey(level, this.getBlockPos()));
    }

    /**
     * Drops the cached survey, so the next ask rescans.
     *
     * <p>For a caller that knows the room changed and wants the altar to notice now rather than within
     * {@link SurveyCache#MAX_AGE_TICKS}. Nothing in the mod calls it yet: the surfaces that will care about the
     * difference — the GUI panel and the in-world tethers — are unbuilt, and wiring it to the block events that
     * do exist would have been a mechanism with no observer. See the spec's section 2 for why those events
     * cannot be the whole answer in any case.
     */
    public void invalidateSurvey() {
        this.survey.invalidate();
    }
}
