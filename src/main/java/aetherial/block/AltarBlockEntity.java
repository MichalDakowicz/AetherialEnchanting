package aetherial.block;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import aetherial.menu.AltarMenu;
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
public class AltarBlockEntity extends BlockEntity implements MenuProvider {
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

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.aetherial.aetherial_altar");
    }

    /**
     * Builds the menu for a player opening the altar.
     *
     * <p>Reached only on the server — {@code AltarBlock} refuses the client side before it gets here — so the
     * cast is safe, and taking the survey at this moment is what makes the panel a snapshot of the room as it
     * was when the screen opened. {@code AltarMenu}'s javadoc says why that is the trade taken for now.
     */
    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        if (!(this.level instanceof ServerLevel serverLevel)) {
            return null;
        }
        return new AltarMenu(containerId, inventory,
            ContainerLevelAccess.create(serverLevel, this.getBlockPos()), this.surveyForOpening(serverLevel));
    }

    /**
     * Sends the server menu's own survey to the client, so the two cannot disagree.
     *
     * <p><b>This is why the block does not write the survey itself.</b> {@code ServerPlayer.openMenu} calls
     * {@code createMenu} <i>first</i> and the extra-data writer second, so a block that scanned the room for
     * the buffer would be taking a second, later reading — one more full scan per open, and two answers where
     * there should be one. Whether they differed would depend on the ordering of two callbacks, which is the
     * worst kind of bug to own.
     *
     * <p>NeoForge's {@code writeClientSideData} is handed the menu that was just built, so there is exactly one
     * survey per open and the client is sent the same object the server is holding.
     */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.getBlockPos());
        AltarMenu.writeSurvey(buffer, menu instanceof AltarMenu altar ? altar.room() : RoomSurvey.empty());
    }

    /**
     * The snapshot the extra-data buffer carries to the client — <b>always freshly scanned</b>.
     *
     * <p>Opening the altar is a player asking "what is my room", and a question a person asked is never
     * answered from a cache. The sequence that forces this is the ordinary one: open the panel, notice a
     * Brazier is missing, place it, open the panel again. Both opens land inside one
     * {@link SurveyCache#MAX_AGE_TICKS} window, so without the invalidation the second would show the room
     * before the Brazier — and a panel that disagrees with the block the player is standing next to is worse
     * than no panel.
     *
     * <p>The cache is not undermined by this. It exists for <i>repeated</i> asks within one interaction — a
     * ritual checking its gates, a renderer drawing tethers every frame — not for the one ask a click makes.
     */
    private RoomSurvey surveyForOpening(ServerLevel level) {
        this.invalidateSurvey();
        return this.survey(level);
    }
}
