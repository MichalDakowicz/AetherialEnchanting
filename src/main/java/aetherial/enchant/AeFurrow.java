package aetherial.enchant;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * Furrow: a hoe that tills a square instead of a block.
 *
 * <p>Cellar {@code 18c015e0}. Levels I–III till a 2x2, 3x3 and 4x4 (see {@link FurrowArea}), the wear is
 * <b>one point per block actually tilled</b>, and it never backlashes — the user's answers, recorded on the
 * entry. There is no roll here, and no line in {@link BacklashEffects}, because an enchantment that ships no
 * {@code enchantment_backlash} entry and no ceiling can never be dangerous (section 9).
 *
 * <h2>Why every block goes through {@code ItemStack.useOn}, and why that needs a guard</h2>
 *
 * <p>The neighbours are tilled by asking the hoe to use itself on them, not by writing farmland into the world
 * directly. That is what gives them everything a vanilla till has for free and this class would otherwise have
 * to copy: the air-above rule, coarse dirt becoming dirt, rooted dirt dropping its hanging roots, the
 * {@code HOE_TILL} tool-modification event other mods hook, the sound, the wear, and — going through the
 * <i>stack's</i> {@code useOn} rather than the item's — NeoForge's block-snapshot placement event, which is what
 * claim and protection mods cancel a placement with. Calling {@code HoeItem.useOn} directly would till through a
 * claim the player could not till in by hand.
 *
 * <p>The price is that the stack's {@code useOn} posts {@link UseItemOnBlockEvent} again, so this handler is
 * re-entered for every neighbour it tills and would start a square from each of them. {@link #tilling} is the
 * guard. It is a plain static because the server thread is the only one that ever gets here past the level
 * check, and it is cleared in a {@code finally} so an exception in one tile cannot leave every later click on
 * the server silently un-furrowed.
 *
 * <h2>The clicked block goes first, and its result is the click's result</h2>
 *
 * <p>The event is posted <i>before</i> vanilla's own {@code useOn}, so it cannot run after it. Rather than
 * till the neighbours first and let vanilla follow — which would till a whole square around a block the hoe
 * then refuses, such as a click on the underside of a block or on stone — this handler tills the clicked block
 * itself, looks at what happened, and only widens on a success. It then cancels the event with that result, so
 * vanilla does not till the clicked block a second time. On a refusal it cancels with the refusal, which is
 * exactly what vanilla would have returned, and nothing has changed in the world.
 *
 * <h2>Sneaking tills one block</h2>
 *
 * <p>The same escape hatch vein mining has, for the same reason: without it there is no way to lay a single
 * furrow beside water or to till one block of an irrigation line, and an enchantment a player cannot switch off
 * is one they stop wanting.
 *
 * <p>Server side only. The client predicts the clicked block from its own vanilla {@code useOn} and takes the
 * server's word for the rest, exactly as it does for a hoe with no enchantment.
 */
public final class AeFurrow {
    private static boolean tilling;

    private AeFurrow() {}

    /** Adds the listener to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeFurrow::onUseItemOnBlock);
    }

    private static void onUseItemOnBlock(UseItemOnBlockEvent event) {
        if (tilling
                || event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK
                || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack tool = event.getItemStack();
        if (player == null || player.isShiftKeyDown() || !tool.is(ItemTags.HOES)) {
            return;
        }

        int enchantmentLevel = AeEnchantmentLevels.of(level, tool, AeEnchantments.FURROW);
        if (enchantmentLevel <= 0) {
            return;
        }

        UseOnContext clicked = event.getUseOnContext();
        BlockPos origin = clicked.getClickedPos();

        tilling = true;
        try {
            InteractionResult result = tool.useOn(clicked);
            if (result.consumesAction()) {
                tillNeighbours(level, player, event, enchantmentLevel, origin, clicked);
            }
            event.cancelWithResult(result);
        } finally {
            tilling = false;
        }
    }

    private static void tillNeighbours(ServerLevel level, Player player, UseItemOnBlockEvent event,
                                       int enchantmentLevel, BlockPos origin, UseOnContext clicked) {
        // Which half of the clicked block the crosshair is over decides which way an even square leans. The
        // hit location is absolute, so the block's centre is subtracted first; a hit exactly on the centre
        // counts as positive, which only matters for a 2x2 or 4x4 and is as good a tie-break as any.
        Vec3 hit = clicked.getClickLocation();
        boolean towardEast = hit.x - (origin.getX() + 0.5) >= 0.0;
        boolean towardSouth = hit.z - (origin.getZ() + 0.5) >= 0.0;

        ItemStack tool = event.getItemStack();
        for (FurrowArea.Offset offset : FurrowArea.offsets(enchantmentLevel, towardEast, towardSouth)) {
            if (offset.dx() == 0 && offset.dz() == 0) {
                continue;
            }
            // A hoe that broke on its last tile is empty, and a square that kept going would till for free
            // with a tool the player no longer holds.
            if (tool.isEmpty()) {
                return;
            }

            BlockPos pos = origin.offset(offset.dx(), 0, offset.dz());

            // The clicked block passed vanilla's checks by being clicked; the neighbours have not. Spawn
            // protection and the world border are what a click would have been refused by, and a chunk that is
            // not loaded is skipped rather than forced to load for the sake of a tile.
            if (!level.isLoaded(pos) || !player.mayInteract(level, pos)) {
                continue;
            }

            // Always the top face, whatever face was clicked. Vanilla's air-above rule refuses a click on the
            // underside of a block, and a neighbour is being tilled from above whichever way the player was
            // looking at the first one.
            BlockHitResult top = new BlockHitResult(
                new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5), Direction.UP, pos, false);
            tool.useOn(new UseOnContext(level, player, event.getHand(), tool, top));
        }
    }
}
