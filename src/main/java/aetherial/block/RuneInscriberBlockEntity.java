package aetherial.block;

import aetherial.menu.RuneMenu;
import aetherial.registry.AeBlockEntities;
import aetherial.ritual.*;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/** Owns the physical inputs while a prepared rune is visibly transferred. Unfinished work is never replayed. */
public final class RuneInscriberBlockEntity extends BlockEntity {
    public record Showing(long startedAt, RitualMotif motif, RitualTiming timing, ItemStack rune) {}
    public record Ending(long resolvedAt, RitualChoreography.Resolution resolution) {}

    private final SimpleContainer inputs = new SimpleContainer(2) {
        @Override public void setChanged() {
            super.setChanged();
            RuneInscriberBlockEntity.this.sync();
        }
    };
    private @Nullable Showing showing;
    private @Nullable Ending ending;
    private RitualParty.@Nullable Resolver payer;
    private ItemStack frozenTarget = ItemStack.EMPTY;
    private ItemStack frozenRune = ItemStack.EMPTY;
    private double rotationOffset;

    public RuneInscriberBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.RUNE_INSCRIBER.get(), pos, state);
    }

    public SimpleContainer inputs() { return this.inputs; }
    public ItemStack item() { return this.inputs.getItem(0); }
    public @Nullable Showing showing() { return this.showing; }
    public @Nullable Ending ending() { return this.ending; }
    public boolean busy() { return this.showing != null; }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (this.level instanceof ServerLevel server) {
            Containers.dropContents(server, pos, this.inputs);
        }
    }

    public AeRuneApplication.Verdict begin(ServerLevel world, RitualParty.Resolver resolver) {
        if (this.busy()) return AeRuneApplication.Verdict.ALREADY_PRESENT;
        var party = resolver.resolve(world);
        if (party.isEmpty()) return AeRuneApplication.Verdict.NEEDS_CURRENCY;
        var verdict = AeRuneApplication.check(world.registryAccess(), this.item(), this.inputs.getItem(1),
            party.get().purse());
        if (verdict != AeRuneApplication.Verdict.ALLOWED) return verdict;
        var carried = AeRunes.enchantments(this.inputs.getItem(1));
        var enchantment = carried.keySet().iterator().next();
        this.frozenTarget = this.item().copy();
        this.frozenRune = this.inputs.getItem(1).copy();
        this.showing = new Showing(world.getGameTime(), RitualMotif.forEnchantment(
            enchantment.unwrapKey().orElseThrow().identifier().toString()),
            AeRitualTiming.of(enchantment, carried.getLevel(enchantment)), this.frozenRune.copy());
        this.ending = null;
        this.payer = resolver;
        for (var viewer : world.players()) {
            if (viewer.containerMenu instanceof RuneMenu menu && menu.isAt(this.worldPosition)) viewer.closeContainer();
        }
        this.sync();
        world.playSound(null, this.worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, .7F, 1.5F);
        return AeRuneApplication.Verdict.ALLOWED;
    }

    public RitualPresentation.Pose presentation(double now) {
        if (this.showing == null) return RitualPresentation.idle(now, this.rotationOffset);
        int duration = this.showing.timing().workTicks();
        if (this.ending == null) {
            return RitualPresentation.work(now, now - this.showing.startedAt(), duration, 0, this.rotationOffset);
        }
        double worked = this.ending.resolvedAt() - this.showing.startedAt();
        return RitualPresentation.ending(now, now - this.ending.resolvedAt(), worked, duration, 0,
            this.ending.resolution() == RitualChoreography.Resolution.SUCCESS,
            this.rotationOffset + RitualPresentation.workSpin(worked, duration), this.showing.timing());
    }

    public static void tick(Level world, BlockPos pos, BlockState state, RuneInscriberBlockEntity inscriber) {
        if (!inscriber.busy()) return;
        if (!(world instanceof ServerLevel server)) {
            RitualParticles.drawRune(world, pos, inscriber);
            return;
        }
        Showing work = inscriber.showing;
        if (inscriber.ending == null && inscriber.payer != null) {
            long elapsed = world.getGameTime() - work.startedAt();
            var party = inscriber.payer.resolve(server);
            if (party.isEmpty() || !ItemStack.matches(inscriber.item(), inscriber.frozenTarget)
                    || !ItemStack.matches(inscriber.inputs.getItem(1), inscriber.frozenRune)) {
                inscriber.resolve(server, RitualChoreography.Resolution.INTERRUPTED);
            } else if (elapsed >= work.timing().workTicks()) {
                var result = AeRuneApplication.apply(world.registryAccess(), inscriber.item(),
                    inscriber.inputs.getItem(1), party.get().purse());
                if (result.succeeded()) {
                    inscriber.inputs.setItem(0, result.output());
                    inscriber.inputs.setChanged();
                    party.get().tell(Component.translatable("message.aetherial.rune.infused"));
                } else {
                    party.get().tell(Component.translatable("message.aetherial.rune."
                        + result.verdict().name().toLowerCase(java.util.Locale.ROOT)));
                }
                inscriber.resolve(server, result.succeeded() ? RitualChoreography.Resolution.SUCCESS
                    : RitualChoreography.Resolution.FAILURE);
            }
        }
        if (inscriber.ending != null
                && world.getGameTime() - inscriber.ending.resolvedAt() >= work.timing().endingTicks()) {
            double worked = inscriber.ending.resolvedAt() - work.startedAt();
            inscriber.rotationOffset += RitualPresentation.workSpin(worked, work.timing().workTicks())
                + RitualPresentation.endingSpin(world.getGameTime() - inscriber.ending.resolvedAt(), worked,
                    work.timing().workTicks(), work.timing());
            inscriber.showing = null;
            inscriber.ending = null;
            inscriber.sync();
        }
    }

    private void resolve(ServerLevel world, RitualChoreography.Resolution resolution) {
        this.ending = new Ending(world.getGameTime(), resolution);
        this.payer = null;
        this.frozenTarget = ItemStack.EMPTY;
        this.frozenRune = ItemStack.EMPTY;
        this.sync();
        world.playSound(null, this.worldPosition, resolution == RitualChoreography.Resolution.SUCCESS
            ? SoundEvents.ENCHANTMENT_TABLE_USE : SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, .7F, 1.2F);
    }

    private void sync() {
        this.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            this.level.sendBlockUpdated(this.worldPosition, this.getBlockState(), this.getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.item().isEmpty()) output.store("target", ItemStack.CODEC, this.item());
        if (!this.inputs.getItem(1).isEmpty()) output.store("rune", ItemStack.CODEC, this.inputs.getItem(1));
    }

    @Override protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.inputs.setItem(0, input.read("target", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        this.inputs.setItem(1, input.read("rune", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        this.showing = input.getString("ritual_motif").map(name -> new Showing(input.getLongOr("ritual_started", 0L),
            named(RitualMotif.class, name, RitualMotif.NONE),
            named(RitualTiming.class, input.getStringOr("ritual_timing", ""), RitualTiming.CORE),
            input.read("ritual_rune", ItemStack.CODEC).orElse(ItemStack.EMPTY))).orElse(null);
        this.ending = this.showing == null ? null : input.getString("ritual_resolution").map(name ->
            new Ending(input.getLongOr("ritual_resolved", 0L),
                named(RitualChoreography.Resolution.class, name, RitualChoreography.Resolution.INTERRUPTED))).orElse(null);
        this.rotationOffset = input.read("ritual_rotation", Codec.DOUBLE).orElse(0.0);
        this.payer = null;
        this.frozenTarget = ItemStack.EMPTY;
        this.frozenRune = ItemStack.EMPTY;
    }

    private static <E extends Enum<E>> E named(Class<E> type, String name, E fallback) {
        try { return Enum.valueOf(type, name); }
        catch (IllegalArgumentException ignored) { return fallback; }
    }

    @Override public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        // Actual inputs persist; presentation and payer never enter disk saves or repeat a paid transfer.
        CompoundTag tag = this.saveCustomOnly(registries);
        tag.putDouble("ritual_rotation", this.rotationOffset);
        if (this.showing != null) {
            tag.putLong("ritual_started", this.showing.startedAt());
            tag.putString("ritual_motif", this.showing.motif().name());
            tag.putString("ritual_timing", this.showing.timing().name());
            ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE), this.showing.rune())
                .result().ifPresent(rune -> tag.put("ritual_rune", rune));
        }
        if (this.ending != null) {
            tag.putLong("ritual_resolved", this.ending.resolvedAt());
            tag.putString("ritual_resolution", this.ending.resolution().name());
        }
        return tag;
    }
}
