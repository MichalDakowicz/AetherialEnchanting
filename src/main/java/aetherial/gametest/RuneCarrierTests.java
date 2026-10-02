package aetherial.gametest;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import aetherial.block.ShelfBlockEntity;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.EnchantmentProfile;
import aetherial.menu.RuneMenu;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRuneBooks;
import aetherial.rune.AeRunes;

/** Tests the actual vanilla factory/catalogues and real legacy component migration, not substitute lists. */
public final class RuneCarrierTests {
    private RuneCarrierTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "rune_factory_and_creative_catalogues_never_publish_books", RuneCarrierTests::catalogue);
        AeGameTest.register(event, "legacy_rune_books_migrate_without_losing_mixed_cargo", RuneCarrierTests::inventory);
        AeGameTest.register(event, "legacy_rune_shelf_books_load_as_physical_runes", RuneCarrierTests::shelf);
        AeGameTest.register(event, "rune_books_are_rejected_by_inscriber_shelf_and_anvil", RuneCarrierTests::refusals);
        if (Boolean.getBoolean("aetherial.testJeiRunes")) RuneJeiTests.register(event);
    }

    private static void catalogue(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        int levels = 0;
        for (String path : EnchantmentProfile.runePaths()) {
            var power = registry.getOrThrow(net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,
                aetherial.AetherialEnchanting.id(path)));
            for (int level = 1; level <= power.value().getMaxLevel(); level++) {
                ItemStack carrier = EnchantmentHelper.createBook(new EnchantmentInstance(power, level));
                require(helper, AeRunes.isPrepared(carrier) && AeRunes.enchantments(carrier).getLevel(power) == level,
                    "shared book factory still creates a Rune book or an incomplete rune: " + path);
                levels++;
            }
        }
        var sharpness = registry.getOrThrow(Enchantments.SHARPNESS);
        require(helper, EnchantmentHelper.createBook(new EnchantmentInstance(sharpness, 3)).is(Items.ENCHANTED_BOOK),
            "ordinary books were replaced");
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, false, helper.getLevel().registryAccess());
        for (var tab : CreativeModeTabs.allTabs()) {
            for (ItemStack stack : tab.getDisplayItems()) require(helper, !AeRuneBooks.hasRunePower(stack),
                "parent creative catalogue still publishes Rune books");
            for (ItemStack stack : tab.getSearchTabDisplayItems()) require(helper, !AeRuneBooks.hasRunePower(stack),
                "creative search catalogue still publishes Rune books");
        }
        Set<String> powers = new HashSet<>();
        int found = 0;
        for (ItemStack stack : CreativeModeTabs.searchTab().getDisplayItems()) {
            if (!AeRunes.isPrepared(stack)) continue;
            powers.add(AeRunes.enchantments(stack).keySet().iterator().next().unwrapKey().orElseThrow().identifier().getPath());
            found++;
        }
        require(helper, powers.equals(EnchantmentProfile.runePaths()) && found == levels,
            "creative search lost Rune powers/levels or duplicated their carriers");
        helper.succeed();
    }

    private static void inventory(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var stasis = registry.getOrThrow(AeEnchantments.STASIS);
        var aim = registry.getOrThrow(AeEnchantments.AIM_ASSIST);
        var mantle = registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE);
        var sharpness = registry.getOrThrow(Enchantments.SHARPNESS);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack mixed = new ItemStack(Items.ENCHANTED_BOOK, 2);
        mixed.enchant(stasis, 2);
        mixed.enchant(aim, 3);
        mixed.enchant(sharpness, 4);
        mixed.set(DataComponents.CUSTOM_NAME, Component.literal("Preserved cargo"));
        ItemStack wingBook = new ItemStack(Items.ENCHANTED_BOOK);
        wingBook.enchant(mantle, 1);
        AePhantomMantle.bind(wingBook, 231);
        player.getInventory().setItem(0, mixed);
        player.getInventory().setItem(1, wingBook);
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerLoggedInEvent(player));
        int stasisCount = 0;
        int aimCount = 0;
        int mantleCount = 0;
        int books = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            require(helper, !AeRuneBooks.hasRunePower(stack), "login migration left a Rune book");
            if (stack.isEmpty()) continue;
            var cargo = AeRunes.enchantments(stack);
            if (stack.is(Items.ENCHANTED_BOOK)) {
                require(helper, cargo.size() == 1 && cargo.getLevel(sharpness) == 4, "ordinary cargo changed");
                books += stack.getCount();
            } else {
                require(helper, AeRunes.isPrepared(stack) && stack.getCount() == 1, "migration produced a stacked/incomplete rune");
                if (cargo.getLevel(stasis) == 2) stasisCount++;
                if (cargo.getLevel(aim) == 3) aimCount++;
                if (cargo.getLevel(mantle) == 1) {
                    mantleCount++;
                    require(helper, AePhantomMantle.wear(stack) == 231, "migration changed physical wing wear");
                } else {
                    require(helper, Component.literal("Preserved cargo").equals(stack.get(DataComponents.CUSTOM_NAME)),
                        "migration lost the custom carrier name");
                }
            }
        }
        require(helper, books == 2 && stasisCount == 2 && aimCount == 2 && mantleCount == 1,
            "migration lost or duplicated a physical copy");
        player.tickCount = 20;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        require(helper, player.getInventory().countItem(AeItems.RUNE.get()) == 5
            && player.getInventory().countItem(Items.ENCHANTED_BOOK) == 2, "migration was not idempotent");
        helper.succeed();
    }

    private static void shelf(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(pos, ShelfBlockEntity.class);
        var mantle = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PHANTOM_MANTLE);
        ItemStack oldBook = new ItemStack(Items.ENCHANTED_BOOK);
        oldBook.enchant(mantle, 1);
        AePhantomMantle.bind(oldBook, 117);
        CompoundTag saved = new CompoundTag();
        saved.put("book_0", ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE,
            helper.getLevel().registryAccess()), oldBook).getOrThrow());
        shelf.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        require(helper, AeRunes.isPrepared(shelf.getItem(0)) && AePhantomMantle.wear(shelf.getItem(0)) == 117,
            "persisted legacy shelf book did not become its physical rune");
        var migrated = shelf.saveCustomOnly(helper.getLevel().registryAccess());
        shelf.clearContent();
        shelf.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), migrated));
        require(helper, AeRunes.isPrepared(shelf.getItem(0)) && shelf.library().size() == 1,
            "migrated shelf carrier did not survive another save/load");
        helper.succeed();
    }

    private static void refusals(GameTestHelper helper) {
        var stasis = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.STASIS);
        ItemStack oldBook = new ItemStack(Items.ENCHANTED_BOOK);
        oldBook.enchant(stasis, 1);
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AeBlocks.RUNE_INSCRIBER.get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        RuneMenu menu = new RuneMenu(0, player.getInventory(), helper.absolutePos(pos));
        require(helper, !menu.slots.get(1).mayPlace(oldBook) && !ShelfBlockEntity.isPhysicalBook(oldBook),
            "Rune book remained a valid workstation/shelf input");
        player.getInventory().setItem(0, oldBook);
        require(helper, menu.quickMoveStack(player, 29).isEmpty() && player.getInventory().getItem(0).is(Items.ENCHANTED_BOOK),
            "Inscriber accepted a Rune book through shift-click");
        TestPurse purse = new TestPurse(10_000, 10_000);
        var result = AeRuneApplication.apply(helper.getLevel().registryAccess(), new ItemStack(Items.DIAMOND_CHESTPLATE), oldBook, purse);
        require(helper, !result.succeeded() && purse.spentNothing() && oldBook.getCount() == 1,
            "Rune book application consumed currency or carrier");
        var anvil = new AnvilUpdateEvent(oldBook, new ItemStack(Items.BOOK), null, oldBook.copy(), 1, 1, player);
        NeoForge.EVENT_BUS.post(anvil);
        require(helper, anvil.isCanceled(), "anvil retained a Rune book through repair/rename");
        helper.succeed();
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
