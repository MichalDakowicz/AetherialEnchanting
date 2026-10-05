package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import aetherial.network.ProspectorRevealPayload;

/** Reveals loaded ore positions only after the mined block's loot has been determined. */
public final class AeProspector {
    private record State(ProspectorRevealPayload reveal, long readyAt) {}
    private static final Map<ServerPlayer, State> STATES = new WeakHashMap<>();
    private static final ThreadLocal<DoubleSupplier> HELD_ROLLS = new ThreadLocal<>();

    private AeProspector() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, AeProspector::onDrops);
    }

    public static DoubleSupplier holdProcRollForTests(DoubleSupplier rolls) {
        DoubleSupplier previous = HELD_ROLLS.get();
        if (rolls == null) HELD_ROLLS.remove(); else HELD_ROLLS.set(rolls);
        return previous;
    }

    public static ProspectorRevealPayload lastReveal(ServerPlayer player) {
        State state = STATES.get(player);
        return state == null ? null : state.reveal;
    }

    private static void onDrops(BlockDropsEvent event) {
        if (!(event.getBreaker() instanceof ServerPlayer player) || player.isCreative()
                || (!event.getState().is(Blocks.STONE) && !event.getState().is(Blocks.DEEPSLATE))
                || !event.getTool().is(ItemTags.PICKAXES)) return;
        int rank = AeEnchantmentLevels.of(event.getLevel(), event.getTool(), AeEnchantments.PROSPECTOR);
        long now = event.getLevel().getGameTime();
        State old = STATES.get(player);
        if (rank == 0 || old != null && now < old.readyAt) return;
        DoubleSupplier held = HELD_ROLLS.get();
        double roll = held == null ? event.getLevel().getRandom().nextDouble() : held.getAsDouble();
        if (!ProspectorRules.activates(rank, roll)) return;

        // This is a derived reveal, not a second mining action. Only Prospector rolls here. Its reviewed
        // consequence adds misinformation while preserving real ores, so it must not cancel the mined block.
        // ServerPlayerGameMode sends a pre-wear copy into BlockDropsEvent. Reading that snapshot is correct
        // for eligibility, but spending its integrity would leave the player's real pickaxe unchanged.
        // A pickaxe broken by this very mining action has no surviving pool to debit.
        var heldTool = player.getMainHandItem();
        var chargedTool = !heldTool.isEmpty() && heldTool.is(event.getTool().getItem())
            ? heldTool : event.getTool();
        var outcome = AeBacklashRoll.roll(event.getLevel().registryAccess(), chargedTool,
            BacklashAction.ORE_REVEAL, AeBacklashDice.of(event.getLevel()));
        boolean fake = outcome.firings().stream().anyMatch(firing -> firing.flavour() == BacklashFlavour.FALSE_ORE);
        List<ProspectorRevealPayload.Outline> outlines = new ArrayList<>();
        BlockPos center = player.blockPosition();
        BlockPos falseOre = null;
        int nonOres = 0;
        int radius = ProspectorRules.RADIUS;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (dx * dx + dy * dy + dz * dz > radius * radius) continue;
                    BlockPos pos = center.offset(dx, dy, dz);
                    if (!event.getLevel().hasChunkAt(pos)) continue;
                    var state = event.getLevel().getBlockState(pos);
                    if (state.is(Tags.Blocks.ORES)) {
                        int color = ProspectorRules.oreColor(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath());
                        outlines.add(new ProspectorRevealPayload.Outline(pos, color));
                    } else if (fake && !state.getCollisionShape(event.getLevel(), pos).isEmpty()) {
                        // Reservoir sampling chooses uniformly among solid non-ore candidates without
                        // allocating another large list. The fake uses exactly the real ore's visual treatment.
                        if (event.getLevel().getRandom().nextInt(++nonOres) == 0) falseOre = pos;
                    }
                }
            }
        }
        if (falseOre != null) {
            int color = outlines.isEmpty() ? ProspectorRules.oreColor("diamond_ore")
                : outlines.get(event.getLevel().getRandom().nextInt(outlines.size())).color();
            outlines.add(new ProspectorRevealPayload.Outline(falseOre, color));
        }
        var reveal = new ProspectorRevealPayload(event.getLevel().dimension().identifier(), outlines,
            now + ProspectorRules.REVEAL_TICKS);
        STATES.put(player, new State(reveal, now + ProspectorRules.COOLDOWN_TICKS));
        // A headless fixture has no connection. Production sends directly to the miner, never trackers.
        if (player.connection != null) PacketDistributor.sendToPlayer(player, reveal);
    }
}
