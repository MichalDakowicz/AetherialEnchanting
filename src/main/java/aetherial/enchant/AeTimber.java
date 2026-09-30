package aetherial.enchant;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import aetherial.enchant.VeinFill.Cell;

/**
 * Timber: an axe that sometimes fells the whole tree from one log.
 *
 * <p>Cellar {@code 26f83fce}. The user's answers, recorded on the entry: each level is a <b>chance</b> that
 * breaking a log fells the tree ({@link TimberChance}: 20 / 40 / 60 / 80 per cent, and certainty at the
 * aetherial level V); the axe takes <b>one point of wear per log</b>; the cluster has to pass an <b>actual tree
 * check</b> ({@link TimberTree}); the leaves come down <b>fast</b>; and silk touch does not carry to them. V is
 * over-cap, so it can backlash, and the backlash is the same <b>slip</b> as vein mining's.
 *
 * <h2>Where it sits, and what the backlash does to it</h2>
 *
 * <p>On {@code BreakBlockEvent}, registered after {@link AeBacklashHandler}. A backlash cancels the event, and a
 * cancelled event never reaches a later listener, so a slipped swing fells nothing without this class checking
 * for it — the same property {@link AeUtilityHandler} relies on and documents, and for the same reason it is a
 * matter of registration order rather than a test. Timber's row in {@link BacklashFlavour} is
 * {@code CONSUME_DROP} on a block break, the row Fortune and vein mining already have, so it needed no new
 * consequence. The base range declares no backlash of its own: only V is past the cap.
 *
 * <h2>Felling is vein mining's break, minus the vein</h2>
 *
 * <p>Every other log goes through {@link AeUtilityHandler#breakExtra}, which repeats
 * {@code ServerPlayerGameMode.destroyBlock}'s order with the real tool — drops, Fortune, stats and the tool's
 * own wear, one point per log, which is the answer the user gave. The struck log is left for the game to break
 * as it would have. The walk reserves its last durability point for that struck log: exhausting the axe inside
 * the event would make vanilla finish the original break with an empty hand and give one log for free. Sneaking
 * skips the whole thing, the escape hatch every tool enchantment here has.
 *
 * <h2>Fast leaf decay, and why silk touch cannot carry</h2>
 *
 * <p>Nothing here breaks a leaf. Felling only removes support, and vanilla's own decay does the rest: a leaf
 * whose nearest log is gone drifts to distance seven and is removed by a random tick, which on a real server can
 * take minutes. This class does not replace that rule; it <i>asks for the random tick sooner</i>. Over the next
 * few seconds it visits the tree's canopy and ticks any leaf the game already considers decaying, so the same
 * leaves go, with the same drops, only quickly. A leaf still held up by another tree is not decaying and is not
 * touched, so a neighbouring tree keeps its foliage.
 *
 * <p>Because decay has no tool, <b>silk touch cannot carry to the leaves by construction</b>: their drops are the
 * ordinary saplings, sticks and apples, never leaf blocks. That is the other half of the user's line, and it needs
 * no code because breaking the leaves with the axe was the alternative that lost. The passes are spread over
 * ticks because distances propagate one block per tick and because sixty leaves at once is a smaller stutter than
 * six hundred.
 *
 * <h2>Replanter, for an axe</h2>
 *
 * <p>An axe that carries Replanter as well plants a sapling where the tree stood. The species is the one the
 * tree's own leaves drop ({@link AeTreeSapling}), and the planting happens a tick later because the struck log
 * is not gone until the event returns. One sapling, at the lowest log; species requiring a two-by-two group
 * still need the player to plant the remaining saplings.
 */
public final class AeTimber {
    /** How many leaves the canopy walk will collect. A big jungle tree is well under it. */
    private static final int FOLIAGE_CAP = 1500;

    /** Enough visits for the full canopy cap plus distance propagation, at most four and a half seconds. */
    private static final int DECAY_PASSES = 30;
    private static final int DECAY_INTERVAL = 3;

    /** The most leaves a single pass will drop, so a large canopy comes down over a moment, not a tick. */
    private static final int DECAY_PER_PASS = 64;

    /** The struck log is removed by the game after the event, so a sapling waits this many ticks for its place. */
    private static final int PLANT_DELAY = 1;

    private record Decay(ResourceKey<Level> dimension, Set<BlockPos> leaves, int passesLeft, long due) {}

    private record Plant(ResourceKey<Level> dimension, BlockPos pos, Player player, Item sapling, long due) {}

    private static final List<Decay> DECAYS = new ArrayList<>();
    private static final List<Plant> PLANTS = new ArrayList<>();

    private AeTimber() {}

    /** Adds the listeners to the game bus. Called once, from the mod constructor, after the backlash handler. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeTimber::onBreakBlock);
        gameBus.addListener(AeTimber::onLevelTick);
        // The jobs hold positions and a player from the world that just closed. A world reloaded in the same
        // game session must not inherit them.
        gameBus.addListener(ServerStoppedEvent.class, event -> {
            DECAYS.clear();
            PLANTS.clear();
        });
    }

    private static void onBreakBlock(BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (!(event.getLevel() instanceof ServerLevel level) || player.isShiftKeyDown()) {
            return;
        }

        ItemStack tool = player.getMainHandItem();
        BlockState struck = event.getState();
        if (!tool.is(ItemTags.AXES) || !struck.is(BlockTags.LOGS)
                || player.gameMode() == null
                || player.blockActionRestricted(level, event.getPos(), player.gameMode())
                || !player.mayInteract(level, event.getPos())) {
            return;
        }

        int enchantmentLevel = AeEnchantmentLevels.of(level, tool, AeEnchantments.TIMBER);
        if (enchantmentLevel <= 0 || !TimberChance.fells(enchantmentLevel, AeTimberDice.of(level).getAsDouble())) {
            return;
        }

        BlockPos origin = event.getPos();
        WorldTerrain terrain = new WorldTerrain(level, struck);
        Optional<TimberTree.Tree> scanned = TimberTree.scan(cell(origin), terrain);
        if (scanned.isEmpty()) {
            return;
        }
        TimberTree.Tree tree = scanned.get();

        // Read now, while the leaves still stand: by the time the sapling goes in they are decaying.
        Optional<Item> sapling = AeEnchantmentLevels.of(level, tool, AeEnchantments.REPLANTER) > 0
            ? tree.leaves().stream()
                .map(leaf -> AeTreeSapling.forLeaves(level, pos(leaf), level.getBlockState(pos(leaf))))
                .flatMap(Optional::stream).findFirst()
            : Optional.empty();

        for (Cell log : tree.logs()) {
            if (log.equals(cell(origin))) {
                continue;
            }
            // Vanilla reads the held stack again after this event. Keep its last point for the original cut,
            // rather than letting the final log drop with no axe and no wear. Unbreakable axes need no reserve.
            if (tool.isEmpty() || (!player.preventsBlockDrops() && tool.isDamageableItem()
                    && tool.getMaxDamage() - tool.getDamageValue() <= 1)) {
                break;
            }
            AeUtilityHandler.breakExtra(level, player, pos(log), tool);
        }

        Set<Cell> canopy = TimberTree.foliage(tree.leaves(), terrain, FOLIAGE_CAP);
        Set<BlockPos> leaves = new LinkedHashSet<>();
        for (Cell leaf : canopy) {
            leaves.add(pos(leaf));
        }
        long now = level.getGameTime();
        DECAYS.add(new Decay(level.dimension(), leaves, DECAY_PASSES, now + DECAY_INTERVAL));

        sapling.ifPresent(item -> PLANTS.add(new Plant(
            level.dimension(), pos(lowest(tree.logs())), player, item, now + PLANT_DELAY)));
    }

    /**
     * The lowest log of the tree. The list is nearest-first, so where several share the lowest height the one
     * nearest the player's cut is kept, and a strict less-than is what keeps it.
     */
    private static Cell lowest(List<Cell> logs) {
        Cell best = logs.get(0);
        for (Cell log : logs) {
            if (log.y() < best.y()) {
                best = log;
            }
        }
        return best;
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || (DECAYS.isEmpty() && PLANTS.isEmpty())) {
            return;
        }
        long now = level.getGameTime();

        for (Iterator<Plant> each = PLANTS.iterator(); each.hasNext();) {
            Plant plant = each.next();
            if (plant.dimension().equals(level.dimension()) && now >= plant.due()) {
                each.remove();
                AeReplanter.plantSapling(level, plant.player(), plant.pos(), plant.sapling());
            }
        }

        List<Decay> next = new ArrayList<>();
        for (Iterator<Decay> each = DECAYS.iterator(); each.hasNext();) {
            Decay decay = each.next();
            if (!decay.dimension().equals(level.dimension()) || now < decay.due()) {
                continue;
            }
            each.remove();
            Set<BlockPos> remaining = decayPass(level, decay.leaves());
            if (!remaining.isEmpty() && decay.passesLeft() > 1) {
                next.add(new Decay(decay.dimension(), remaining, decay.passesLeft() - 1, now + DECAY_INTERVAL));
            }
        }
        DECAYS.addAll(next);
    }

    /**
     * One visit to the canopy: ticks the leaves the game already considers decaying, up to the per-pass limit.
     *
     * @return the leaves worth visiting again — the ones still standing, whether or not they are decaying yet
     */
    private static Set<BlockPos> decayPass(ServerLevel level, Set<BlockPos> leaves) {
        Set<BlockPos> remaining = new HashSet<>();
        int dropped = 0;
        for (BlockPos pos : leaves) {
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof LeavesBlock)) {
                continue;
            }
            if (dropped < DECAY_PER_PASS && state.isRandomlyTicking()) {
                // The block's own random tick: it checks that the leaf is decaying, drops its ordinary loot with
                // no tool, and removes itself. The same code that would have run, sooner.
                state.randomTick(level, pos, level.getRandom());
                dropped++;
                if (level.getBlockState(pos).getBlock() instanceof LeavesBlock) {
                    remaining.add(pos);
                }
            } else {
                remaining.add(pos);
            }
        }
        return remaining;
    }

    private static Cell cell(BlockPos pos) {
        return new Cell(pos.getX(), pos.getY(), pos.getZ());
    }

    private static BlockPos pos(Cell cell) {
        return new BlockPos(cell.x(), cell.y(), cell.z());
    }

    /** The world as the tree check sees it: logs of the struck kind, and leaves nobody placed. */
    private record WorldTerrain(ServerLevel level, BlockState struck) implements TimberTree.Terrain {
        @Override
        public boolean isLog(Cell cell) {
            BlockPos pos = pos(cell);
            return this.level.isLoaded(pos) && this.level.getBlockState(pos).is(this.struck.getBlock());
        }

        @Override
        public boolean isNaturalLeaf(Cell cell) {
            BlockPos pos = pos(cell);
            if (!this.level.isLoaded(pos)) {
                return false;
            }
            BlockState state = this.level.getBlockState(pos);
            return state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT)
                && !state.getValue(LeavesBlock.PERSISTENT);
        }
    }
}
