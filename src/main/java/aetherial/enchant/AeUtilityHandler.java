package aetherial.enchant;

import java.util.List;
import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.registry.AeBlockTags;

/**
 * Section 9's utility powers, done to blocks in a world: <b>vein mining</b> and <b>auto-smelt</b>.
 *
 * <p>Section 9 is candid about what these are — they <i>"drift from the enchanting fantasy and compete with
 * mods players already have"</i> — and about what earns them their place: the backlash. Both take
 * {@link BacklashFlavour#CONSUME_DROP} on a {@link BacklashAction#BLOCK_BREAK}, which is the row Fortune
 * already has and which the user settled as a slip. <b>Neither needed a new consequence, and neither adds a
 * line to {@link BacklashEffects}.</b>
 *
 * <p><b>The roll is not here.</b> {@link AeBacklashHandler} already watches {@code BreakBlockEvent} and cancels
 * it when something fizzles. A cancelled event does not reach a listener that has not asked for cancelled
 * events, and this class has not — so a swing that backlashed never gets here, and a vein is never mined by a
 * swing that was supposed to have slipped. That is a property of the registration order rather than a check,
 * which is why it is written down: {@code AeBacklashHandler.register} runs first, from the mod constructor.
 *
 * <h2>Why the vein is broken the long way round</h2>
 *
 * <p>The obvious call is {@code level.destroyBlock(pos, true, player)}, and it is wrong twice over. It passes
 * <b>{@code ItemStack.EMPTY} as the tool</b>, so every extra block would drop as though it had been broken by
 * hand: <b>no Fortune, no Silk Touch</b>, and auto-smelt — which reads the tool off the drops event — would not
 * see them either. A vein-mining Fortune pickaxe would have given Fortune on the one block the player struck
 * and plain drops on the rest, which is the kind of thing a player notices, cannot explain, and reports as the
 * enchantment being broken.
 *
 * <p>So {@link #breakExtra} repeats what {@code ServerPlayerGameMode.destroyBlock} does, in its order:
 * {@code playerWillDestroy}, then the harvest check, then {@code mineBlock} for the tool's own wear, then
 * {@code onDestroyedByPlayer}, then {@code playerDestroy} — which is what finally calls {@code dropResources}
 * with the real tool. Doing it by hand instead would make this mod the sole author of what a broken block does.
 *
 * <p><b>None of that re-enters this class.</b> {@code BreakBlockEvent} is fired only by
 * {@code ServerPlayerGameMode.destroyBlock} and its client twin — verified in the sources, because an earlier
 * draft of this class carried a re-entrancy guard against a recursion that cannot happen. {@code BlockDropsEvent}
 * <i>is</i> fired for each extra block, which is exactly how auto-smelt composes with vein mining without
 * either enchantment knowing the other exists.
 */
public final class AeUtilityHandler {
    /**
     * The smelting lookup, built once.
     *
     * <p>{@code RecipeManager.createCheck} is vanilla's own caching front end — the furnace uses the same one —
     * so a tool breaking a stack of ore is not a full recipe scan per drop.
     */
    private static final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> SMELTING =
        RecipeManager.createCheck(RecipeType.SMELTING);

    private AeUtilityHandler() {}

    /** Adds the utility listeners to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeUtilityHandler::onBreakBlock);
        gameBus.addListener(AeUtilityHandler::onBlockDrops);
    }

    /** Vein mining. The rest of the vein comes with the block the player struck. */
    private static void onBreakBlock(BreakBlockEvent event) {
        Player player = event.getPlayer();
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }

        // Shift suppresses the vein, which is the escape hatch the enchantment needs: without it there is no
        // way to take a single block out of a wall you are standing in, and an enchantment you cannot switch
        // off is one a player stops wanting. Read from the server's own copy of the sneak flag, which is
        // synced, so it is the state at the moment of the break rather than whatever arrived last.
        if (player.isShiftKeyDown()) {
            return;
        }

        BlockState struck = event.getState();

        // Ores only. Without this a vein-mining shovel takes a chunk out of a gravel bank, which is a much
        // larger enchantment than section 9 describes -- see AeBlockTags.ORES.
        if (!struck.is(AeBlockTags.ORES)) {
            return;
        }

        ItemStack tool = player.getMainHandItem();
        int limit = UtilityPowers.veinLimit(levelOf(level, tool, AeEnchantments.VEIN_MINING));
        if (limit <= 0) {
            return;
        }

        BlockPos origin = event.getPos();

        List<VeinFill.Cell> vein = VeinFill.around(
            new VeinFill.Cell(origin.getX(), origin.getY(), origin.getZ()),
            limit,
            cell -> level.getBlockState(new BlockPos(cell.x(), cell.y(), cell.z())).is(struck.getBlock()));

        for (VeinFill.Cell cell : vein) {
            // Stops the moment the tool gives out. A vein that kept going after the pickaxe broke would be the
            // enchantment handing out free blocks, and section 9's whole argument for these two is that they
            // are paid for.
            if (tool.isEmpty()) {
                break;
            }
            breakExtra(level, player, new BlockPos(cell.x(), cell.y(), cell.z()), tool);
        }
    }

    /**
     * Breaks one extra block of the vein exactly as the player breaking it themselves would.
     *
     * <p>The order is vanilla's, from {@code ServerPlayerGameMode.destroyBlock}, and each step is doing
     * something: {@code playerWillDestroy} spawns the particles and angers piglins, {@code canHarvestBlock}
     * decides whether anything drops at all, {@code mineBlock} is what wears the tool down — so there is no
     * durability call in this class — and {@code playerDestroy} is what awards the stat, costs the player
     * exhaustion, and drops the block <i>with the tool</i>, which is what makes Fortune, Silk Touch and
     * auto-smelt all work on it.
     *
     * <p>{@code destroyedWith} is a copy taken before {@code mineBlock}, matching vanilla: the drops are
     * decided by the tool as it was when it struck, not by what is left of it afterwards.
     */
    static void breakExtra(ServerLevel level, Player player, BlockPos pos, ItemStack tool) {
        GameType mode = player.gameMode();
        if (!level.isLoaded(pos) || !player.mayInteract(level, pos) || mode == null
                || player.blockActionRestricted(level, pos, mode)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;

        BlockState adjusted = state.getBlock().playerWillDestroy(level, pos, state, player);
        // Creative's original cut bypasses both wear and drops. Extras must take that same branch, rather
        // than turning a creative fell into a source of survival loot.
        if (player.preventsBlockDrops()) {
            if (adjusted.onDestroyedByPlayer(level, pos, player, tool.copy(), false, level.getFluidState(pos))) {
                adjusted.getBlock().destroy(level, pos, adjusted);
            }
            return;
        }
        boolean canHarvest = adjusted.canHarvestBlock(level, pos, player);

        ItemStack destroyedWith = tool.copy();
        tool.mineBlock(level, adjusted, pos, player);

        boolean removed = adjusted.onDestroyedByPlayer(
            level, pos, player, destroyedWith, canHarvest, level.getFluidState(pos));
        if (removed) {
            // Vanilla calls destroy after removal even when the tool cannot harvest drops; skipping it used
            // to omit the block's removal callback for every vein and, now, for Timber's extra logs.
            adjusted.getBlock().destroy(level, pos, adjusted);
            if (canHarvest) {
                adjusted.getBlock().playerDestroy(level, player, pos, adjusted, blockEntity, destroyedWith);
            }
        }
    }

    /**
     * Auto-smelt. The drops arrive as what a furnace would have made of them.
     *
     * <p>On {@code BlockDropsEvent} rather than on the break, because this is about what fell rather than about
     * what happened — which is also what lets it apply to the blocks vein mining took without either
     * enchantment knowing about the other.
     */
    private static void onBlockDrops(BlockDropsEvent event) {
        ServerLevel level = event.getLevel();

        // Ores only, for the same reason as the vein: otherwise every cobble becomes stone and every sand
        // becomes glass, on every swing, forever.
        if (!event.getState().is(AeBlockTags.ORES)) {
            return;
        }
        if (levelOf(level, event.getTool(), AeEnchantments.AUTO_SMELT) <= 0) {
            return;
        }

        float experience = 0.0F;
        for (ItemEntity drop : event.getDrops()) {
            Optional<Smelted> smelted = smelted(level, drop.getItem());
            if (smelted.isPresent()) {
                experience += smelted.get().experience();
                drop.setItem(smelted.get().stack());
            }
        }

        if (experience > 0.0F) {
            event.setDroppedExperience(event.getDroppedExperience() + orbsFor(level, experience));
        }
    }

    /** One smelted drop: what it became, and what a furnace would have paid for doing it. */
    private record Smelted(ItemStack stack, float experience) {}

    /**
     * Turns a fractional experience total into whole orbs, the way a furnace does.
     *
     * <p>Vanilla's own arithmetic from {@code AbstractFurnaceBlockEntity.createExperience}: the whole part
     * always, and the remainder as a chance. Copied rather than rounded because most smelting recipes pay a
     * fraction — raw iron is 0.7 — and rounding each one down would quietly pay nothing for the commonest ore
     * in the game, while rounding up would pay more than a furnace for the same work.
     */
    private static int orbsFor(ServerLevel level, float experience) {
        int whole = Mth.floor(experience);
        float fraction = Mth.frac(experience);
        if (fraction != 0.0F && level.getRandom().nextFloat() < fraction) {
            whole++;
        }
        return whole;
    }

    /**
     * What a furnace would make of this stack, or empty when it would make nothing.
     *
     * <p>The count is carried across rather than assumed to be one: a Fortune pickaxe drops several raw ore at
     * once, and a smelt that returned a single ingot for them would be a silent theft of the rest.
     *
     * <p><b>The experience comes with it.</b> A furnace pays for smelting and auto-smelt was paying nothing —
     * found in play. It is returned alongside the stack rather than awarded here, because the drops event is
     * the one place that knows how much the block was already worth.
     */
    private static Optional<Smelted> smelted(ServerLevel level, ItemStack drop) {
        if (drop.isEmpty()) {
            return Optional.empty();
        }

        SingleRecipeInput input = new SingleRecipeInput(drop);
        Optional<RecipeHolder<SmeltingRecipe>> recipe = SMELTING.getRecipeFor(input, level);
        if (recipe.isEmpty()) {
            return Optional.empty();
        }

        ItemStack result = recipe.get().value().assemble(input);
        if (result.isEmpty()) {
            return Optional.empty();
        }

        int smeltedCount = drop.getCount();
        result.setCount(result.getCount() * smeltedCount);

        // Per input item, exactly as a furnace pays: a Fortune pickaxe's three raw ore are three smelts and
        // three smelts' worth of experience, not one.
        return Optional.of(new Smelted(result, recipe.get().value().experience() * smeltedCount));
    }

    /**
     * What level of this enchantment the stack carries.
     *
     * <p>Reads {@link DataComponents#ENCHANTMENTS} directly, for the same reason {@link AeBacklashRoll} does:
     * {@code getEnchantmentsForCrafting} routes an enchanted book to {@code STORED_ENCHANTMENTS}, and a book in
     * a player's hand is cargo rather than a tool.
     */
    private static int levelOf(ServerLevel level, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (stack.isEmpty()) {
            return 0;
        }

        ItemEnchantments enchantments = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        if (enchantments.isEmpty()) {
            return 0;
        }

        return level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(enchantment)
            .map(enchantments::getLevel)
            .orElse(0);
    }
}
