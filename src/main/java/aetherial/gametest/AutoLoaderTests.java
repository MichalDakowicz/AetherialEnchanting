package aetherial.gametest;

import java.util.List;
import java.util.UUID;

import com.mojang.authlib.GameProfile;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeAutoLoader;
import aetherial.enchant.AutoLoaderState;
import aetherial.registry.AeDataComponents;

/**
 * Fires real crossbows and steps {@link AeAutoLoader#advance} by hand, because a mock player is never added to
 * the level and so never receives the player tick the listener runs on.
 */
public final class AutoLoaderTests {
    /**
     * Ticks spent between an automatic load and the shot that spends it. Any positive number would do; the first
     * cases here fired on the very tick of the load and so never gave the player tick a chance to run over a
     * charged crossbow, which is where the chain used to lose its stage.
     */
    private static final int DELAY_BEFORE_SHOT = 5;

    private AutoLoaderTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "autoloader_i_charges_one_extra_arrow_only_while_held", 110,
            AutoLoaderTests::levelOne);
        AeGameTest.register(event, "autoloader_ii_charges_two_extra_arrows_in_inventory", 130,
            AutoLoaderTests::levelTwo);
        AeGameTest.register(event, "autoloader_i_ends_its_chain_when_the_extra_shot_waits",
            helper -> delayedChain(helper, 1));
        AeGameTest.register(event, "autoloader_ii_ends_its_chain_when_the_extra_shots_wait",
            helper -> delayedChain(helper, 2));
        AeGameTest.register(event, "autoloader_load_during_a_manual_charge_draws_one_arrow",
            AutoLoaderTests::automaticFinishesFirst);
        AeGameTest.register(event, "autoloader_manual_charge_mid_countdown_draws_one_arrow",
            AutoLoaderTests::manualFinishesFirst);
        AeGameTest.register(event, "autoloader_countdown_does_not_reequip_the_held_crossbow",
            AutoLoaderTests::countdownKeepsCrossbowEquipped);
    }

    private static void levelOne(GameTestHelper helper) {
        Player player = shooter(helper);
        ItemStack weapon = weapon(helper, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        fire(helper, player, weapon);
        int duration = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, player), 1);
        AutoLoaderState state = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (state == null || state.stage() != 1 || state.ticksRemaining() != duration) {
            helper.fail(Component.literal("Autoloader I did not queue first passive charge"));
        }

        player.getInventory().setItem(8, weapon);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        advance(player, 5);
        AutoLoaderState paused = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (paused == null || paused.ticksRemaining() != duration) {
            helper.fail(Component.literal("Autoloader I continued outside the hand"));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().setItem(8, ItemStack.EMPTY);
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 1) {
            helper.fail(Component.literal("Autoloader I failed to load one arrow: charged="
                + CrossbowItem.isCharged(weapon) + " ammo=" + player.getInventory().countItem(Items.ARROW)
                + " state=" + weapon.get(AeDataComponents.AUTOLOADER_STATE.get())));
        }
        fire(helper, player, weapon);
        if (weapon.has(AeDataComponents.AUTOLOADER_STATE.get())) {
            helper.fail(Component.literal("Autoloader I queued a third shot"));
        }
        helper.succeed();
    }

    private static void levelTwo(GameTestHelper helper) {
        Player player = shooter(helper);
        ItemStack weapon = weapon(helper, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 2));
        fire(helper, player, weapon);
        int duration = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, player), 2);
        player.getInventory().setItem(8, weapon);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 1) {
            helper.fail(Component.literal("Autoloader II did not load from inventory: charged="
                + CrossbowItem.isCharged(weapon) + " ammo=" + player.getInventory().countItem(Items.ARROW)
                + " state=" + weapon.get(AeDataComponents.AUTOLOADER_STATE.get())));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().setItem(8, ItemStack.EMPTY);
        fire(helper, player, weapon);
        AutoLoaderState state = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (state == null || state.stage() != 2) {
            helper.fail(Component.literal("Autoloader II did not queue third shot"));
        }
        advance(player, duration);
        if (!CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 0) {
            helper.fail(Component.literal("Autoloader II did not load third arrow"));
        }
        fire(helper, player, weapon);
        if (weapon.has(AeDataComponents.AUTOLOADER_STATE.get())) {
            helper.fail(Component.literal("Autoloader II queued a fourth shot"));
        }
        helper.succeed();
    }

    /**
     * The chain as it is actually played: the loaded crossbow sits in the hand for a while before the player
     * shoots it. Ammo is plentiful on purpose, so a chain that never ends shows up as another load rather than
     * hiding behind an empty quiver.
     */
    private static void delayedChain(GameTestHelper helper, int level) {
        Player player = shooter(helper);
        ItemStack weapon = weapon(helper, level);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 8));
        fire(helper, player, weapon);
        int duration = AutoLoaderState.duration(CrossbowItem.getChargeDuration(weapon, player), level);
        for (int stage = 1; stage <= level; stage++) {
            advance(player, duration + DELAY_BEFORE_SHOT);
            AutoLoaderState loaded = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
            if (!CrossbowItem.isCharged(weapon) || loaded == null || loaded.stage() != stage) {
                helper.fail(Component.literal("Autoloader " + level + " lost stage " + stage + " before its shot:"
                    + " charged=" + CrossbowItem.isCharged(weapon) + " state=" + loaded));
            }
            fire(helper, player, weapon);
        }
        AutoLoaderState after = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (after != null) {
            helper.fail(Component.literal("Autoloader " + level + " queued automatic reload " + after.stage()
                + " after its last extra shot"));
        }
        advance(player, duration + DELAY_BEFORE_SHOT);
        if (CrossbowItem.isCharged(weapon) || player.getInventory().countItem(Items.ARROW) != 8 - level) {
            helper.fail(Component.literal("Autoloader " + level + " kept loading past its chain: charged="
                + CrossbowItem.isCharged(weapon) + " ammo=" + player.getInventory().countItem(Items.ARROW)));
        }
        helper.succeed();
    }

    /**
     * The player starts a manual charge a few ticks before the countdown ends, so the automatic load lands under
     * the use. Vanilla's {@code onUseTick} only loads a crossbow that is not already charged, and that is the
     * whole of the protection: the automatic load must write to the very stack the use is holding.
     */
    private static void automaticFinishesFirst(GameTestHelper helper) {
        ChargingPlayer player = new ChargingPlayer(helper);
        ItemStack weapon = weapon(helper, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 4));
        fire(helper, player, weapon);
        int manual = CrossbowItem.getChargeDuration(weapon, player);
        int automatic = AutoLoaderState.duration(manual, 1);
        advance(player, automatic - 3);
        startCharging(helper, player, weapon);
        int loadedAt = -1;
        for (int tick = 0; tick < manual + DELAY_BEFORE_SHOT; tick++) {
            player.useTick(helper);
            AeAutoLoader.advance(player);
            if (loadedAt < 0 && CrossbowItem.isCharged(weapon)) {
                loadedAt = tick;
            }
        }
        player.releaseUsingItem();
        assertOneLoad(helper, player, weapon, 4, "automatic load under a manual charge");
        if (loadedAt < 0 || loadedAt >= manual) {
            helper.fail(Component.literal("Automatic load did not land inside the manual charge: tick " + loadedAt));
        }

        // The shot is the automatic one, so for level I it must end the chain rather than start another.
        AutoLoaderState loaded = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (loaded == null || loaded.stage() != 1 || loaded.ticksRemaining() != 0) {
            helper.fail(Component.literal("Automatic load under a manual charge lost its stage: " + loaded));
        }
        fire(helper, player, weapon);
        if (weapon.has(AeDataComponents.AUTOLOADER_STATE.get())) {
            helper.fail(Component.literal("Automatically loaded shot under a manual charge started another chain"));
        }
        helper.succeed();
    }

    /**
     * The manual charge finishes with the countdown still running. Vanilla loads through
     * {@code tryLoadProjectiles}, whose hook ends the chain at once, and the countdown must never reach zero on
     * the loaded crossbow and draw a second arrow over the first.
     */
    private static void manualFinishesFirst(GameTestHelper helper) {
        ChargingPlayer player = new ChargingPlayer(helper);
        ItemStack weapon = weapon(helper, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        player.getInventory().add(new ItemStack(Items.ARROW, 4));
        fire(helper, player, weapon);
        int manual = CrossbowItem.getChargeDuration(weapon, player);
        int automatic = AutoLoaderState.duration(manual, 1);
        startCharging(helper, player, weapon);
        int loadedAt = -1;
        AutoLoaderState leftByLoad = null;
        for (int tick = 0; tick < automatic + DELAY_BEFORE_SHOT; tick++) {
            player.useTick(helper);
            if (loadedAt < 0 && CrossbowItem.isCharged(weapon)) {
                loadedAt = tick;
                // Read before the player tick, which would clear a leftover countdown too: the hook is the guard
                // that has to hold on its own, because only it can tell which load was the manual one.
                leftByLoad = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
            }
            AeAutoLoader.advance(player);
        }
        player.releaseUsingItem();
        assertOneLoad(helper, player, weapon, 4, "manual charge mid-countdown");
        if (loadedAt < 0 || loadedAt >= automatic - 1) {
            helper.fail(Component.literal("Manual charge did not finish inside the countdown: tick " + loadedAt));
        }
        if (leftByLoad != null) {
            helper.fail(Component.literal("Manual load did not end the automatic chain: " + leftByLoad));
        }

        // A manually loaded shot starts a fresh chain.
        fire(helper, player, weapon);
        AutoLoaderState fresh = weapon.get(AeDataComponents.AUTOLOADER_STATE.get());
        if (fresh == null || fresh.stage() != 1 || fresh.ticksRemaining() != automatic) {
            helper.fail(Component.literal("Manually loaded shot did not start a fresh chain: " + fresh));
        }
        helper.succeed();
    }

    /**
     * The countdown rewrites its component on the held stack every tick, and the client is sent every rewrite.
     * The hand renderer keeps a held item in place only while {@code ItemStack.matchesIgnoringComponents} with
     * {@code DataComponentType::ignoreSwapAnimation} says the new stack is the old one, so that predicate is asserted
     * here exactly as the renderer asks it. Whether the crossbow then visibly stays put needs a client.
     */
    private static void countdownKeepsCrossbowEquipped(GameTestHelper helper) {
        for (int level = 1; level <= 2; level++) {
            Player player = shooter(helper);
            ItemStack weapon = weapon(helper, level);
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            player.getInventory().add(new ItemStack(Items.ARROW, 1));
            fire(helper, player, weapon);
            advance(player, 1);
            ItemStack before = player.getMainHandItem().copy();
            AeAutoLoader.advance(player);
            ItemStack after = player.getMainHandItem().copy();
            AutoLoaderState state = after.get(AeDataComponents.AUTOLOADER_STATE.get());
            // Without a real write this case would pass whatever the flag said.
            if (state == null || state.ticksRemaining() == 0 || ItemStack.matches(before, after)) {
                helper.fail(Component.literal("Autoloader " + level + " countdown did not tick mid-countdown: "
                    + state));
            }
            if (!ItemStack.matchesIgnoringComponents(before, after, DataComponentType::ignoreSwapAnimation)) {
                helper.fail(Component.literal("Autoloader " + level
                    + " countdown tick makes the hand renderer re-equip the held crossbow"));
            }
        }
        helper.succeed();
    }

    private static void startCharging(GameTestHelper helper, ChargingPlayer player, ItemStack weapon) {
        if (!weapon.use(helper.getLevel(), player, InteractionHand.MAIN_HAND).consumesAction()
                || player.getUseItem() != weapon) {
            helper.fail(Component.literal("Crossbow did not start a manual charge"));
        }
    }

    private static void assertOneLoad(GameTestHelper helper, Player player, ItemStack weapon, int ammoBefore,
                                      String order) {
        ChargedProjectiles charged = weapon.getOrDefault(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.EMPTY);
        int drawn = ammoBefore - player.getInventory().countItem(Items.ARROW);
        if (drawn != 1 || charged.itemCopies().size() != 1) {
            helper.fail(Component.literal("Autoloader " + order + " drew " + drawn + " arrows for "
                + charged.itemCopies().size() + " loaded"));
        }
    }

    private static Player shooter(GameTestHelper helper) {
        return place(helper, helper.makeMockPlayer(GameType.SURVIVAL));
    }

    private static <T extends Player> T place(GameTestHelper helper, T player) {
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        player.setXRot(0.0F);
        player.setYRot(0.0F);
        return player;
    }

    private static ItemStack weapon(GameTestHelper helper, int level) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.AUTOLOADER);
        if (enchantment.value().getMaxLevel() != 2
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)
                || new ItemStack(Items.BOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Autoloader definition is not crossbow-only with two levels"));
        }
        ItemStack weapon = new ItemStack(Items.CROSSBOW);
        weapon.enchant(enchantment, level);
        weapon.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        return weapon;
    }

    private static void fire(GameTestHelper helper, Player player, ItemStack weapon) {
        ((CrossbowItem)weapon.getItem()).performShooting(helper.getLevel(), player,
            InteractionHand.MAIN_HAND, weapon, 3.15F, 1.0F, null);
    }

    private static void advance(Player player, int ticks) {
        for (int i = 0; i < ticks; i++) {
            AeAutoLoader.advance(player);
        }
    }

    /**
     * A mock player whose held use can be stepped, which {@code makeMockPlayer}'s cannot: nothing ticks a player
     * that was never added to the level, and {@code LivingEntity.updatingUsingItem} is private.
     *
     * <p>Its protected half, {@code updateUsingItem}, is the part that matters — it posts NeoForge's use-tick
     * event and runs {@code CrossbowItem.onUseTick}, which is where a manual charge loads. The private half only
     * swaps in a replaced stack through {@code canContinueUsing} or stops the use. On the server the autoloader
     * writes into the stack being used rather than replacing it, so {@link #useTick} asserts that identity
     * instead of reimplementing the swap; a test that reimplemented it would pass whatever the swap did.
     *
     * <p>Driving the whole {@code tick()} was the alternative, and it would move and collide a player that is
     * not in the level.
     */
    private static final class ChargingPlayer extends Player {
        ChargingPlayer(GameTestHelper helper) {
            super(helper.getLevel(), new GameProfile(UUID.randomUUID(), "test-mock-player"));
            place(helper, this);
        }

        @Override
        public GameType gameMode() {
            return GameType.SURVIVAL;
        }

        @Override
        public boolean isClientAuthoritative() {
            return false;
        }

        void useTick(GameTestHelper helper) {
            if (!this.isUsingItem() || this.getUseItem() != this.getMainHandItem()) {
                helper.fail(Component.literal("Manual charge lost its crossbow: using=" + this.isUsingItem()));
            }
            this.updateUsingItem(this.getUseItem());
        }
    }
}
