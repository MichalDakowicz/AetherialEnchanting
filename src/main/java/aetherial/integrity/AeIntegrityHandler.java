package aetherial.integrity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Keeps every item a player is carrying in line with the pool it has earned.
 *
 * <p><b>Why a sweep and not a hook on the enchantment write.</b> The obvious place is where the component is
 * written — {@code EnchantmentHelper.updateEnchantments} and {@code setEnchantments}, which between them are
 * every vanilla route: the table, the anvil, {@code /enchant} and loot generation. Neither is handed a
 * {@code RegistryAccess}, and the pool needs one, because whether an enchantment can backlash at base level is
 * a datapack registry lookup. Reaching for the server singleton to get one would work and would be the kind of
 * static global that is null in datagen, null on a client with no world, and impossible to test.
 *
 * <p>The sweep has no such problem and covers strictly more: an item enchanted by another mod, an item that
 * arrived in a chest, an item whose ceiling changed because a datapack was reloaded. <b>§14 needs that last
 * breadth</b> — loot is exempt from the Brazier rule on purpose, so <i>a found dangerous item fades as its
 * integrity runs out</i>, and that sentence requires a found item to be given a pool by something that never
 * saw it created.
 *
 * <p><b>Throttled, and the clock is checked first.</b> This runs twenty times a second per player and the
 * overwhelmingly common answer is that nothing changed, so the tick test comes before anything is read off the
 * player — the same shape, and the same reason, as {@code AeRenewalHandler}.
 *
 * <p><b>The whole inventory, not just the equipped slots.</b> Renewal repairs what is worn because repairing a
 * chest full of spares would make integrity a problem solved by owning backpacks. Granting is the opposite
 * case: a player who enchants a sword at a table and puts it in their pack should find it has a pool when they
 * pull it out, and the bar in the slot is drawn wherever the item sits. Forty-one stacks twice a second is a
 * component read each.
 *
 * <p>Server side. {@link AeIntegrityGrant} writes components.
 */
public final class AeIntegrityHandler {
    /**
     * How often the sweep runs, in ticks.
     *
     * <p>Ten, so a pool appears within half a second of an item earning one — fast enough that a player who
     * types {@code /enchant} and looks at their hotbar sees the bar rather than wonders where it is, and slow
     * enough that the scan is not on the hot path. Not a tuning number so much as a responsiveness one; the
     * roll's own backstop is what makes correctness independent of it.
     */
    public static final int INTERVAL_TICKS = 10;

    private AeIntegrityHandler() {}

    /** Adds the sweep to the game bus. Called once, from the mod constructor. */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeIntegrityHandler::onPlayerTick);
    }

    /**
     * Whether this is a sweep tick.
     *
     * <p>Public and taking the time rather than reading a clock, so the arithmetic is testable and so a
     * gametest can drive the sweep on the tick it chooses instead of waiting for one.
     */
    public static boolean isSweepTick(long gameTime) {
        return gameTime % INTERVAL_TICKS == 0;
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!isSweepTick(level.getGameTime())) {
            return;
        }
        sweep(level, player);
    }

    /**
     * Brings every stack this player carries into line.
     *
     * <p>Separated from the listener so a gametest can call it without a tick, which is the only way to test a
     * throttled sweep without either waiting or faking the clock.
     */
    public static void sweep(ServerLevel level, ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            AeIntegrityGrant.ensureFor(level.registryAccess(), inventory.getItem(slot));
        }
    }
}
