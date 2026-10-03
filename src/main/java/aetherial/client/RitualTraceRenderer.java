package aetherial.client;

import java.util.WeakHashMap;

import aetherial.AetherialEnchanting;
import aetherial.block.AltarBlockEntity;
import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Render-only objects keep animated traces out of server entity registries and ritual transactions. */
public final class RitualTraceRenderer extends GeoObjectRenderer<RitualTraceRenderer.Trace, Void, GeoRenderState> {
    private static final DataTicket<String> ASSET = DataTicket.create("aetherial_ritual_asset", String.class);
    private final WeakHashMap<AltarBlockEntity, Bundle> instances = new WeakHashMap<>();

    private record Bundle(long startedAt, Trace operation, @Nullable Trace motif) {}
    public record Frames(GeoRenderState operation, @Nullable GeoRenderState motif) {}

    public RitualTraceRenderer() {
        super(new Model());
    }

    public @Nullable Frames extract(AltarBlockEntity altar, float partialTick) {
        var showing = altar.showing();
        if (showing == null) {
            this.instances.remove(altar);
            return null;
        }
        double elapsed = altar.getLevel().getGameTime() + partialTick - showing.startedAt();
        if (elapsed < 0 || elapsed > showing.kind().durationTicks()) return null;
        Bundle bundle = this.instances.get(altar);
        if (bundle == null || bundle.startedAt() != showing.startedAt()) {
            bundle = new Bundle(showing.startedAt(), new Trace(showing.scene().asset()),
                showing.motif().asset() == null ? null : new Trace(showing.motif().asset()));
            this.instances.put(altar, bundle);
        }
        double normalizedTicks = showing.kind().progress(elapsed) * 20.0;
        return new Frames(this.frame(bundle.operation(), normalizedTicks, partialTick),
            bundle.motif() == null ? null : this.frame(bundle.motif(), normalizedTicks, partialTick));
    }

    private GeoRenderState frame(Trace trace, double normalizedTicks, float partialTick) {
        trace.ticks = normalizedTicks;
        var state = this.fillRenderState(trace, null, this.createRenderState(trace, null), partialTick);
        state.addGeckolibData(DataTickets.PACKED_LIGHT, 0xF000F0);
        return state;
    }

    @Override
    public long getInstanceId(Trace trace, @Nullable Void ignored) {
        // Each altar's operation owns its cache. Sharing a global asset instance would blend concurrent rites.
        return 0;
    }

    @Override
    public void addRenderData(Trace trace, @Nullable Void ignored, GeoRenderState state, float partialTick) {
        state.addGeckolibData(ASSET, trace.asset);
        state.addGeckolibData(DataTickets.TICK, trace.ticks);
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<GeoRenderState> pass) {
        // The altar renderer already supplies the item's working-space origin; the object default adds .5 twice.
    }

    public static final class Trace implements GeoAnimatable {
        private final String asset;
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this, false);
        private double ticks;

        private Trace(String asset) {
            this.asset = asset;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new SyncedController(this.asset));
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return this.cache;
        }
    }

    private static final class SyncedController extends AnimationController<Trace> {
        private SyncedController(String asset) {
            super("work", 0, test -> test.setAndContinue(RawAnimation.begin()
                .thenPlayAndHold("animation." + asset + ".perform")));
        }

        @Override
        protected void initializeNewAnimation(Trace trace, GeoRenderState state, GeoModel<Trace> model,
                                              double previousSpeed, int previousTransitionTicks) {
            super.initializeNewAnimation(trace, state, model, previousSpeed, previousTransitionTicks);
            // Native controllers normally begin on first sight. Seek once from the server clock so a late viewer
            // sees the current act; subsequent frames use GeckoLib's normal delta-time progression.
            if (this.timeline != null) {
                this.timelineTime = state.getGeckolibData(DataTickets.TICK) / 20.0;
                this.animationPoint = this.timeline.createAnimationPoint(this.timelineTime, this.animationPoint,
                    this.easingOverride);
            }
        }
    }

    private static final class Model extends GeoModel<Trace> {
        @Override
        public Identifier getModelResource(GeoRenderState state) {
            return AetherialEnchanting.id("ritual/" + state.getGeckolibData(ASSET));
        }

        @Override
        public Identifier getTextureResource(GeoRenderState state) {
            return AetherialEnchanting.id("textures/ritual/trace.png");
        }

        @Override
        public Identifier getAnimationResource(Trace trace) {
            return AetherialEnchanting.id("ritual/" + trace.asset);
        }
    }
}
