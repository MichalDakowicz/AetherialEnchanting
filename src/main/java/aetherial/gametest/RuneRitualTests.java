package aetherial.gametest;

import aetherial.block.RuneInscriberBlockEntity;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.menu.RuneMenu;
import aetherial.registry.AeBlocks;
import aetherial.ritual.*;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Real block tickers, input custody, commit boundaries and transient late-viewer state. */
public final class RuneRitualTests {
    private static final BlockPos AT = new BlockPos(0, 1, 0);
    private RuneRitualTests() {}

    public static void register(RegisterGameTestsEvent event) {
        for (var power : java.util.List.of(AeEnchantments.PHANTOM_MANTLE, AeEnchantments.STASIS,
                AeEnchantments.AIM_ASSIST, AeEnchantments.SOULBOUND, AeEnchantments.RENEWAL)) {
            AeGameTest.register(event, "rune_ritual_stages_and_syncs_" + power.identifier().getPath(), 270,
                helper -> success(helper, power));
        }
        AeGameTest.register(event, "rune_ritual_disconnect_returns_unspent_inputs", 120, RuneRitualTests::disconnect);
        AeGameTest.register(event, "rune_ritual_rechecks_currency_at_infusion", 200, RuneRitualTests::unpaid);
        AeGameTest.register(event, "rune_ritual_break_drops_each_physical_input_once", 60, RuneRitualTests::broken);
        AeGameTest.register(event, "idle_rune_inscriber_break_cannot_refund_dropped_inputs", RuneRitualTests::idleBroken);
    }

    private static RuneInscriberBlockEntity fixture(GameTestHelper helper, ResourceKey<Enchantment> key) {
        helper.setBlock(AT, AeBlocks.RUNE_INSCRIBER.get());
        var entity = helper.getBlockEntity(AT, RuneInscriberBlockEntity.class);
        var power = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        var target = new ItemStack(key.equals(AeEnchantments.AIM_ASSIST) ? Items.BOW : Items.DIAMOND_CHESTPLATE);
        target.setDamageValue(31);
        var rune = AeRunes.create(power, 1);
        if (key.equals(AeEnchantments.PHANTOM_MANTLE)) AePhantomMantle.bind(rune, 137);
        entity.inputs().setItem(0, target);
        entity.inputs().setItem(1, rune);
        return entity;
    }

    private static void success(GameTestHelper helper, ResourceKey<Enchantment> key) {
        var entity = fixture(helper, key);
        var party = new TestParty(new TestPurse(100_000, 100_000));
        var original = entity.item().copy();
        var rune = entity.inputs().getItem(1).copy();
        var price = AeRuneApplication.price(rune);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = new RuneMenu(0, player.getInventory(), helper.absolutePos(AT));
        require(helper, entity.begin(helper.getLevel(), party.resolver()) == AeRuneApplication.Verdict.ALLOWED,
            "eligible rune did not begin");
        require(helper, entity.showing().timing() == RitualTiming.CORE
            && entity.showing().motif() == RitualMotif.forEnchantment(key.identifier().toString())
            && entity.showing().motif() != RitualMotif.NONE, "core rune lost its tier or selected visual identity");
        require(helper, party.wallet().spentNothing() && ItemStack.matches(entity.item(), original)
            && ItemStack.matches(entity.inputs().getItem(1), rune), "start consumed payment or altered physical inputs");
        require(helper, !menu.slots.get(0).mayPickup(player) && !menu.slots.get(1).mayPickup(player)
            && !menu.slots.get(0).mayPlace(original) && !menu.slots.get(1).mayPlace(rune)
            && menu.quickMoveStack(player, 0).isEmpty(), "busy workstation allowed another menu to take an input");
        menu.removed(player);
        require(helper, ItemStack.matches(entity.item(), original) && ItemStack.matches(entity.inputs().getItem(1), rune),
            "closing the menu removed inputs from an active ceremony");
        helper.runAfterDelay(12, () -> {
            var late = loaded(helper, entity.getUpdateTag(helper.getLevel().registryAccess()));
            var disk = loaded(helper, entity.saveCustomOnly(helper.getLevel().registryAccess()));
            require(helper, late.busy() && late.showing().startedAt() == entity.showing().startedAt()
                && late.showing().timing() == RitualTiming.CORE && late.showing().motif() == entity.showing().motif()
                && ItemStack.matches(late.showing().rune(), rune)
                && late.presentation(helper.getLevel().getGameTime()).equals(entity.presentation(helper.getLevel().getGameTime())),
                "late viewer lost rune, identity or shared pose clock");
            require(helper, !disk.busy() && ItemStack.matches(disk.item(), original)
                && ItemStack.matches(disk.inputs().getItem(1), rune), "disk replayed unfinished work or lost actual inputs");
        });
        helper.runAfterDelay(RitualTiming.CORE.workTicks() - 2, () -> require(helper,
            entity.ending() == null && party.wallet().spentNothing() && entity.item().getEnchantments().isEmpty(),
            "rune was applied before its infusion boundary"));
        helper.runAfterDelay(RitualTiming.CORE.workTicks() + 2, () -> {
            var power = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
            require(helper, entity.ending() != null && entity.ending().resolution() == RitualChoreography.Resolution.SUCCESS
                && entity.item().getEnchantments().getLevel(power) == 1 && entity.inputs().getItem(1).isEmpty()
                && entity.item().getDamageValue() == 31 && party.wallet().essenceSpent() == price.essence()
                && party.wallet().experienceSpent() == price.experience(), "infusion did not commit exactly one priced transfer");
            if (key.equals(AeEnchantments.PHANTOM_MANTLE)) require(helper, AePhantomMantle.wear(entity.item()) == 137,
                "visible wing binding discarded transported wing wear");
            var late = loaded(helper, entity.getUpdateTag(helper.getLevel().registryAccess()));
            require(helper, late.ending().equals(entity.ending()) && late.showing().motif() == entity.showing().motif()
                && ItemStack.matches(late.item(), entity.item())
                && late.presentation(helper.getLevel().getGameTime()).equals(entity.presentation(helper.getLevel().getGameTime())),
                "late viewer replayed work rather than seeking successful infusion");
        });
        helper.runAfterDelay(RitualTiming.CORE.totalTicks() + 4, () -> {
            require(helper, !entity.busy() && entity.ending() == null && entity.presentation(helper.getLevel().getGameTime()).height() < 1.23
                && party.wallet().essenceSpent() == price.essence() && party.wallet().experienceSpent() == price.experience(),
                "ceremony did not settle or charged twice");
            require(helper, menu.slots.get(0).mayPickup(player), "completed item remained locked");
            helper.succeed();
        });
    }

    private static void disconnect(GameTestHelper helper) {
        var entity = fixture(helper, AeEnchantments.STASIS);
        var target = entity.item().copy();
        var rune = entity.inputs().getItem(1).copy();
        var party = new TestParty(new TestPurse(100_000, 100_000));
        var connected = new AtomicBoolean(true);
        entity.begin(helper.getLevel(), level -> connected.get() ? Optional.of(party) : Optional.empty());
        helper.runAfterDelay(10, () -> connected.set(false));
        helper.runAfterDelay(14, () -> require(helper, entity.ending() != null
            && entity.ending().resolution() == RitualChoreography.Resolution.INTERRUPTED
            && party.wallet().spentNothing() && ItemStack.matches(target, entity.item())
            && ItemStack.matches(rune, entity.inputs().getItem(1)), "payer leaving consumed or completed a rune"));
        helper.runAfterDelay(96, () -> {
            require(helper, !entity.busy() && party.wallet().spentNothing()
                && ItemStack.matches(target, entity.item()) && ItemStack.matches(rune, entity.inputs().getItem(1)),
                "interruption failed to release unchanged inputs");
            helper.succeed();
        });
    }

    private static void unpaid(GameTestHelper helper) {
        var entity = fixture(helper, AeEnchantments.STASIS);
        var target = entity.item().copy();
        var rune = entity.inputs().getItem(1).copy();
        var party = new TestParty(new TestPurse(100_000, 100_000));
        entity.begin(helper.getLevel(), party.resolver());
        helper.runAfterDelay(10, () -> party.wallet().loseEverything());
        helper.runAfterDelay(164, () -> {
            require(helper, entity.ending() != null && entity.ending().resolution() == RitualChoreography.Resolution.FAILURE
                && party.wallet().spentNothing() && ItemStack.matches(target, entity.item())
                && ItemStack.matches(rune, entity.inputs().getItem(1)), "unpaid infusion consumed or celebrated a rune");
            helper.succeed();
        });
    }

    private static void broken(GameTestHelper helper) {
        var entity = fixture(helper, AeEnchantments.PHANTOM_MANTLE);
        var party = new TestParty(new TestPurse(100_000, 100_000));
        entity.begin(helper.getLevel(), party.resolver());
        helper.runAfterDelay(10, () -> {
            helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
            var drops = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM, AT, 1.5).stream()
                .map(ItemEntity::getItem).toList();
            int targets = drops.stream().filter(stack -> stack.is(Items.DIAMOND_CHESTPLATE)
                && stack.getEnchantments().isEmpty() && stack.getDamageValue() == 31).mapToInt(ItemStack::getCount).sum();
            int runes = drops.stream().filter(AeRunes::isPrepared).filter(stack -> AePhantomMantle.wear(stack) == 137)
                .mapToInt(ItemStack::getCount).sum();
            require(helper, targets == 1 && runes == 1 && party.wallet().spentNothing(),
                "breaking workstation lost or copied a physical input: targets=" + targets + ", runes=" + runes);
            helper.succeed();
        });
    }

    private static RuneInscriberBlockEntity loaded(GameTestHelper helper, CompoundTag tag) {
        var entity = new RuneInscriberBlockEntity(helper.absolutePos(AT), AeBlocks.RUNE_INSCRIBER.get().defaultBlockState());
        entity.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
        return entity;
    }

    private static void idleBroken(GameTestHelper helper) {
        fixture(helper, AeEnchantments.PHANTOM_MANTLE);
        // Vanilla refunds only into ServerPlayer inventories. A plain mock Player would hide duplication
        // by silently discarding its refund; the falsification pass exposed that first fixture's weakness.
        var player = helper.makeMockServerPlayerInLevel();
        try {
            var menu = new RuneMenu(0, player.getInventory(), helper.absolutePos(AT));
            helper.getLevel().destroyBlock(helper.absolutePos(AT), true);
            var drops = helper.getEntities(net.minecraft.world.entity.EntityTypes.ITEM, AT, 1.5).stream()
                .map(ItemEntity::getItem).toList();
            int targets = drops.stream().filter(stack -> stack.is(Items.DIAMOND_CHESTPLATE))
                .mapToInt(ItemStack::getCount).sum();
            int runes = drops.stream().filter(AeRunes::isPrepared).mapToInt(ItemStack::getCount).sum();
            // Replacing with the same block type must not make a stale menu valid or restore its custody.
            helper.setBlock(AT, AeBlocks.RUNE_INSCRIBER.get());
            require(helper, !menu.stillValid(player) && menu.quickMoveStack(player, 0).isEmpty()
                && !menu.slots.get(0).mayPickup(player), "stale menu reached already dropped input stacks");
            menu.removed(player);
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                var stack = player.getInventory().getItem(slot);
                if (stack.is(Items.DIAMOND_CHESTPLATE)) targets += stack.getCount();
                if (AeRunes.isPrepared(stack)) runes += stack.getCount();
            }
            require(helper, targets == 1 && runes == 1,
                "closing a broken workstation's menu refunded a second copy of dropped inputs");
            helper.succeed();
        } finally {
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
