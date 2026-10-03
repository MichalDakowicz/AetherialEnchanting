package aetherial.gametest;

import java.util.List;
import java.util.function.BiConsumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.artifact.AeArtifactCrafting;
import aetherial.artifact.AeArtifacts;
import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.AeSealStrip;
import aetherial.enchant.AeUnbreakable;
import aetherial.enchant.EnchantingTab;
import aetherial.essence.AeEssence;
import aetherial.extract.AePurse;
import aetherial.library.AeLibrary;
import aetherial.menu.AltarLayout;
import aetherial.menu.AltarMenu;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;
import aetherial.repair.AeAltarRepair;
import aetherial.ritual.RitualCost;
import aetherial.rune.AeRunes;

/** Real Creative menu commits and altar ticks, rather than a test purse claiming to be Creative. */
final class CreativeAltarTests {
    private static final int BUDGET = 280;
    private static final BlockPos ALTAR = new BlockPos(1, 1, 1);
    private static final BlockPos BOOKS = new BlockPos(1, 1, 5);
    private static final List<BlockPos> PEDESTALS = List.of(new BlockPos(2, 1, 1), new BlockPos(1, 1, 2),
        new BlockPos(2, 1, 2), new BlockPos(2, 1, 3), new BlockPos(3, 1, 2));

    static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "creative_altar_standard_extraction_keeps_stock_and_currency", BUDGET,
            helper -> extraction(helper, Enchantments.SHARPNESS, 3, false));
        AeGameTest.register(event, "creative_altar_overlevel_extraction_needs_no_payment_or_blank_book", BUDGET,
            helper -> extraction(helper, Enchantments.SHARPNESS, 6, false));
        AeGameTest.register(event, "creative_altar_core_extraction_needs_no_blank_rune", BUDGET,
            helper -> extraction(helper, AeEnchantments.PHANTOM_MANTLE, 1, true));
        AeGameTest.register(event, "creative_altar_curse_to_book_needs_no_payment_or_blank_book", BUDGET,
            CreativeAltarTests::curse);
        AeGameTest.register(event, "creative_altar_inscription_keeps_pedestal_reagents", BUDGET,
            helper -> inscription(helper, false));
        AeGameTest.register(event, "creative_altar_rune_craft_needs_no_artifact_elytra_or_reagents", BUDGET,
            helper -> inscription(helper, true));
        AeGameTest.register(event, "creative_altar_library_inscription_retains_actual_stored_carrier", BUDGET,
            CreativeAltarTests::library);
        AeGameTest.register(event, "creative_altar_item_repair_is_full_and_keeps_materials", BUDGET,
            helper -> repair(helper, false));
        AeGameTest.register(event, "creative_altar_wing_repair_needs_no_membranes", BUDGET,
            helper -> repair(helper, true));
        AeGameTest.register(event, "creative_altar_repair_mode_switch_preserves_committed_materials", BUDGET,
            CreativeAltarTests::repairModeSwitch);
        AeGameTest.register(event, "creative_altar_all_offers_and_reroll_keep_levels_lapis_and_essence", BUDGET,
            CreativeAltarTests::offers);
        AeGameTest.register(event, "creative_altar_all_artifact_recipes_need_no_ingredients", CreativeAltarTests::artifacts);
        AeGameTest.register(event, "creative_altar_mending_and_split_filing_need_no_blank_books", CreativeAltarTests::filing);
        AeGameTest.register(event, "creative_altar_server_rechecks_mode_and_preserves_item_restrictions",
            CreativeAltarTests::restrictions);
    }

    private static void extraction(GameTestHelper helper, ResourceKey<Enchantment> key, int level, boolean rune) {
        withCreative(helper, (player, altar) -> {
            Holder<Enchantment> power = holder(helper, key);
            ItemStack target = new ItemStack(rune ? Items.DIAMOND_CHESTPLATE : Items.DIAMOND_SWORD);
            target.enchant(power, level);
            if (rune) AePhantomMantle.bind(target, 37);
            altar.itemContainer().setItem(0, target);
            if (level == 3) {
                helper.getBlockEntity(BOOKS, BookStorageBlockEntity.class).insert(new ItemStack(Items.BOOK, 8));
                AeEssence.setPoints(player, 23);
                player.giveExperienceLevels(7);
            }
            AltarMenu menu = menu(altar, player, AltarLayout.Page.EXTRACTION);
            menu.clickMenuButton(player, 1);
            afterRitual(helper, player, altar, () -> {
                require(helper, altar.item().getEnchantments().getLevel(power) == 0, "Creative extraction did not finish");
                boolean carrier = false;
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (AeRunes.enchantments(stack).getLevel(power) == level) {
                        carrier = rune ? AeRunes.isRune(stack) && AePhantomMantle.wear(stack) == 37
                            : stack.is(Items.ENCHANTED_BOOK);
                    }
                }
                require(helper, carrier, "Creative extraction lost its physical carrier or bonded wear");
                require(helper, altar.blankBooks(helper.getLevel()) == (level == 3 ? 8 : 0),
                    "Creative extraction spent stocked books");
                require(helper, AeEssence.balance(player) == (level == 3 ? 23 : 0)
                    && player.experienceLevel == (level == 3 ? 7 : 0), "Creative extraction charged currency");
            });
        });
    }

    private static void curse(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            var curse = holder(helper, Enchantments.VANISHING_CURSE);
            ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
            sword.enchant(curse, 1);
            altar.itemContainer().setItem(0, sword);
            menu(altar, player, AltarLayout.Page.EXTRACTION).clickMenuButton(player,
                1 | AltarMenu.fateBits(aetherial.curse.CurseFate.TO_BOOK));
            afterRitual(helper, player, altar, () -> {
                require(helper, altar.item().getEnchantments().getLevel(curse) == 0, "Creative curse stayed on item");
                boolean booked = false;
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    booked |= EnchantmentHelper.getEnchantmentsForCrafting(player.getInventory().getItem(slot))
                        .getLevel(curse) == 1;
                }
                require(helper, booked && altar.blankBooks(helper.getLevel()) == 0, "Creative purge lost free book result");
                emptyWallet(helper, player);
            });
        });
    }

    private static void inscription(GameTestHelper helper, boolean core) {
        withCreative(helper, (player, altar) -> {
            var power = holder(helper, core ? AeEnchantments.PHANTOM_MANTLE : Enchantments.SHARPNESS);
            int level = core ? 1 : 3;
            altar.itemContainer().setItem(0, new ItemStack(core ? AeItems.RUNE.get() : Items.DIAMOND_SWORD));
            if (!core) {
                List<ItemStack> stock = List.of(new ItemStack(Items.LAPIS_LAZULI, 64),
                    new ItemStack(Items.AMETHYST_SHARD, 64), new ItemStack(Items.DIAMOND, 64),
                    new ItemStack(AeItems.AETHERIAL_TOME.get(), 64));
                for (int i = 0; i < stock.size(); i++) {
                    helper.getBlockEntity(PEDESTALS.get(i), PedestalBlockEntity.class).setOffering(stock.get(i));
                }
            }
            AltarMenu menu = menu(altar, player, AltarLayout.Page.INSCRIPTION);
            int index = menu.inscriptionCatalog().indexOf(power);
            require(helper, menu.inscriptionVerdict(power, level, AeInscription.Source.CRAFT, player).allowed(),
                "Creative preview refused waived recipe");
            if (core) menu.clickMenuButton(player, AltarMenu.prepareOfferingsButtonId(index, level));
            menu.clickMenuButton(player, AltarMenu.inscriptionButtonId(index, level, AeInscription.Source.CRAFT));
            afterRitual(helper, player, altar, () -> {
                require(helper, EnchantmentHelper.getEnchantmentsForCrafting(altar.item()).getLevel(power) == level,
                    "Creative inscription did not write chosen level");
                for (int i = 0; i < PEDESTALS.size(); i++) {
                    int expected = !core && i < 4 ? 64 : 0;
                    require(helper, helper.getBlockEntity(PEDESTALS.get(i), PedestalBlockEntity.class).offering()
                        .getCount() == expected, "Creative inscription consumed or manufactured pedestal stock");
                }
                if (core) require(helper, AeRunes.isRune(altar.item())
                    && altar.item().has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)
                    && AePhantomMantle.wear(altar.item()) == 0, "free Phantom Mantle lost fresh glider bond");
                emptyWallet(helper, player);
            });
        });
    }

    private static void library(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            var power = holder(helper, AeEnchantments.RICOCHET);
            var entry = AeLibrary.entryOf(power, 1);
            ItemStack stored = EnchantmentHelper.createBook(new EnchantmentInstance(power, 1));
            stored.set(DataComponents.CUSTOM_NAME, Component.literal("retained carrier"));
            require(helper, altar.fileAll(helper.getLevel(), List.of(stored)), "fixture failed to stock shelf");
            altar.itemContainer().setItem(0, new ItemStack(Items.BOW));
            AltarMenu menu = menu(altar, player, AltarLayout.Page.INSCRIPTION);
            menu.clickMenuButton(player, AltarMenu.inscriptionButtonId(menu.inscriptionCatalog().indexOf(power),
                1, AeInscription.Source.LIBRARY));
            afterRitual(helper, player, altar, () -> {
                require(helper, altar.item().getEnchantments().getLevel(power) == 1
                    && altar.library(helper.getLevel()).count(entry) == 1
                    && ItemStack.matches(stored, altar.copyBook(helper.getLevel(), entry)),
                    "Creative library inscription consumed or rewrote actual stored carrier");
                emptyWallet(helper, player);
            });
        });
    }

    private static void repair(GameTestHelper helper, boolean wings) {
        withCreative(helper, (player, altar) -> {
            ItemStack target = new ItemStack(wings ? Items.DIAMOND_CHESTPLATE : Items.DIAMOND_PICKAXE);
            target.setDamageValue(91);
            if (wings) {
                target.enchant(holder(helper, AeEnchantments.PHANTOM_MANTLE), 1);
                AePhantomMantle.bind(target, 79);
            } else {
                helper.getBlockEntity(PEDESTALS.getFirst(), PedestalBlockEntity.class)
                    .setOffering(new ItemStack(Items.DIAMOND, 64));
            }
            altar.itemContainer().setItem(0, target);
            var pool = wings ? AeAltarRepair.Pool.WINGS : AeAltarRepair.Pool.ITEM;
            AltarMenu menu = menu(altar, player, AltarLayout.Page.REPAIR);
            require(helper, menu.repairQuote(pool, player).allowed() && menu.repairQuote(pool, player).essence() == 0,
                "Creative repair preview still charges materials or essence");
            menu.clickMenuButton(player, AltarMenu.repairButtonId(pool));
            afterRitual(helper, player, altar, () -> {
                require(helper, wings ? AePhantomMantle.wear(altar.item()) == 0 && altar.item().getDamageValue() == 91
                    : altar.item().getDamageValue() == 0, "Creative repair did not restore chosen pool");
                require(helper, helper.getBlockEntity(PEDESTALS.getFirst(), PedestalBlockEntity.class).offering()
                    .getCount() == (wings ? 0 : 64), "Creative repair spent pedestal material");
                emptyWallet(helper, player);
            });
        });
    }

    private static void offers(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            player.giveExperienceLevels(7);
            AeEssence.setPoints(player, 23);
            altar.lapisContainer().setItem(0, new ItemStack(Items.LAPIS_LAZULI, 64));
            for (int offer = 0; offer < EnchantingTab.FOURTH; offer++) {
                altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
                AltarMenu menu = menu(altar, player, AltarLayout.Page.ENCHANTING);
                require(helper, !menu.offer(offer).isEmpty(), "fixture has no instant offer");
                menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | offer);
                require(helper, !altar.item().getEnchantments().isEmpty(), "Creative instant offer did not enchant");
            }
            altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
            AltarMenu menu = menu(altar, player, AltarLayout.Page.ENCHANTING);
            int seed = player.getEnchantmentSeed();
            menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | AltarMenu.REROLL);
            require(helper, player.getEnchantmentSeed() != seed, "Creative reroll did not reseed offers");
            var chosen = menu.offer(EnchantingTab.FOURTH);
            require(helper, !chosen.isEmpty(), "fixture has no fourth offer");
            menu.clickMenuButton(player, AltarMenu.ENCHANT_FLAG | EnchantingTab.FOURTH);
            afterRitual(helper, player, altar, () -> {
                for (var power : chosen) require(helper,
                    altar.item().getEnchantments().getLevel(power.enchantment()) == power.level(),
                    "Creative fourth offer lost its promised enchantment");
                require(helper, player.experienceLevel == 7 && AeEssence.balance(player) == 23
                    && altar.lapisContainer().getItem(0).getCount() == 64, "Creative offers/reroll spent payment stock");
            });
        });
    }

    private static void repairModeSwitch(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            player.getAbilities().instabuild = false;
            AeEssence.setPoints(player, 100);
            var pedestal = helper.getBlockEntity(PEDESTALS.getFirst(), PedestalBlockEntity.class);
            pedestal.setOffering(new ItemStack(Items.DIAMOND, 64));
            ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
            pick.setDamageValue(91);
            altar.itemContainer().setItem(0, pick);
            AltarMenu menu = menu(altar, player, AltarLayout.Page.REPAIR);
            require(helper, menu.repairQuote(AeAltarRepair.Pool.ITEM, player).essence() > 0,
                "mode-switch fixture did not start with a paid Survival quote");
            menu.clickMenuButton(player, AltarMenu.repairButtonId(AeAltarRepair.Pool.ITEM));
            player.getAbilities().instabuild = true;
            pedestal.setOffering(new ItemStack(Items.PHANTOM_MEMBRANE, 64));
            afterRitual(helper, player, altar, () -> require(helper, altar.item().getDamageValue() == 0
                && pedestal.offering().is(Items.PHANTOM_MEMBRANE) && pedestal.offering().getCount() == 64
                && AeEssence.balance(player) == 100, "Creative mode switch kept charging committed repair material"));
        });
    }

    private static void artifacts(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            AltarMenu menu = menu(altar, player, AltarLayout.Page.ARTIFACTS);
            var recipes = AeArtifactCrafting.recipes();
            for (int i = 0; i < recipes.size(); i++) {
                altar.itemContainer().setItem(0, ItemStack.EMPTY);
                menu.clickMenuButton(player, AltarMenu.ARTIFACT_FLAG | i);
                require(helper, altar.item().is(AeArtifacts.item(recipes.get(i).id())),
                    "Creative artifact recipe still needs physical ingredients");
            }
            for (BlockPos pos : PEDESTALS) require(helper,
                helper.getBlockEntity(pos, PedestalBlockEntity.class).offering().isEmpty(), "artifact craft invented stock");
            emptyWallet(helper, player);
            completeNow(helper, player);
        });
    }

    private static void filing(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            var mending = holder(helper, Enchantments.MENDING);
            ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
            pick.enchant(mending, 1);
            AeUnbreakable.seal(pick);
            altar.itemContainer().setItem(0, pick);
            require(helper, AeSealStrip.isOwed(pick, mending), "fixture has no owed Mending");
            AltarMenu menu = menu(altar, player, AltarLayout.Page.EXTRACTION);
            menu.clickMenuButton(player, AltarMenu.FILE_OWED_FLAG | 1);
            require(helper, altar.item().getEnchantments().getLevel(mending) == 0
                && altar.library(helper.getLevel()).count(AeLibrary.entryOf(mending, 1)) == 1,
                "Creative owed-Mending filing still needs blank book");
            var sharpness = holder(helper, Enchantments.SHARPNESS);
            var unbreaking = holder(helper, Enchantments.UNBREAKING);
            ItemStack book = EnchantmentHelper.createBook(new EnchantmentInstance(sharpness, 3));
            book.enchant(unbreaking, 3);
            player.getInventory().setItem(9, book);
            menu.clicked(1, 1, ContainerInput.QUICK_MOVE, player);
            require(helper, altar.library(helper.getLevel()).count(AeLibrary.entryOf(sharpness, 3)) == 1
                && altar.library(helper.getLevel()).count(AeLibrary.entryOf(unbreaking, 3)) == 1
                && player.getInventory().getItem(9).isEmpty() && altar.blankBooks(helper.getLevel()) == 0,
                "Creative split filing charged blank books or broke explicit storage transfer");
            emptyWallet(helper, player);
            completeNow(helper, player);
        });
    }

    private static void restrictions(GameTestHelper helper) {
        withCreative(helper, (player, altar) -> {
            var sharpness = holder(helper, Enchantments.SHARPNESS);
            altar.itemContainer().setItem(0, new ItemStack(Items.BOOK, 2));
            AltarMenu menu = menu(altar, player, AltarLayout.Page.INSCRIPTION);
            int button = AltarMenu.inscriptionButtonId(menu.inscriptionCatalog().indexOf(sharpness), 3,
                AeInscription.Source.CRAFT);
            menu.clickMenuButton(player, button);
            require(helper, !altar.ritualRunning(), "Creative free mode bypassed one-item restriction");
            altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));
            require(helper, menu.inscriptionVerdict(sharpness, 3, AeInscription.Source.CRAFT, player).allowed(),
                "Creative menu cannot preview free recipe");
            player.getAbilities().instabuild = false;
            menu.clickMenuButton(player, button);
            require(helper, !altar.ritualRunning() && !AePurse.forAltar(player).isFree()
                && !menu.inscriptionVerdict(sharpness, 3, AeInscription.Source.CRAFT, player).allowed(),
                "stale Creative menu gave Survival a free ritual");
            altar.itemContainer().setItem(0, ItemStack.EMPTY);
            menu.setPage(AltarLayout.Page.ARTIFACTS);
            menu.clickMenuButton(player, AltarMenu.ARTIFACT_FLAG);
            require(helper, altar.item().isEmpty(), "Survival artifact craft waived missing ingredients");
            emptyWallet(helper, player);
            completeNow(helper, player);
        });
    }

    private static void withCreative(GameTestHelper helper, BiConsumer<ServerPlayer, AltarBlockEntity> body) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            GameType.CREATIVE.updatePlayerAbilities(player.getAbilities());
            AeEssence.setPoints(player, 0);
            player.giveExperienceLevels(-player.experienceLevel);
            for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
                if (helper.getBlockState(ALTAR.offset(x, 0, z)).is(Blocks.BARRIER)) {
                    helper.setBlock(ALTAR.offset(x, 0, z), Blocks.AIR);
                }
            }
            helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
            helper.setBlock(new BlockPos(3, 1, 1), AeBlocks.UNBINDING_STONE.get());
            helper.setBlock(new BlockPos(1, 1, 3), AeBlocks.BRAZIER.get());
            helper.setBlock(new BlockPos(5, 1, 3), AeBlocks.BRAZIER.get());
            helper.setBlock(new BlockPos(3, 1, 5), AeBlocks.WARDING_OBELISK.get());
            helper.setBlock(new BlockPos(5, 1, 1), AeBlocks.SHELF.get());
            helper.setBlock(BOOKS, AeBlocks.BOOK_STORAGE.get());
            for (BlockPos pos : PEDESTALS) helper.setBlock(pos, AeBlocks.PEDESTAL.get());
            require(helper, player.hasInfiniteMaterials() && AePurse.forAltar(player).isFree()
                && AePurse.readingAltar(player).isFree() && !AePurse.of(player).isFree(),
                "Creative altar policy lost real abilities or affected unrelated purses");
            body.accept(player, helper.getBlockEntity(ALTAR, AltarBlockEntity.class));
        } catch (RuntimeException error) {
            removePlayer(helper, player);
            throw error;
        }
    }

    private static AltarMenu menu(AltarBlockEntity altar, ServerPlayer player, AltarLayout.Page page) {
        AltarMenu menu = (AltarMenu) altar.createMenu(91, player.getInventory(), player);
        menu.setPage(page);
        return menu;
    }

    private static void afterRitual(GameTestHelper helper, ServerPlayer player, AltarBlockEntity altar, Runnable check) {
        require(helper, altar.ritualRunning(), "Creative menu refused free ritual commit");
        int duration = altar.ritual().timing().workTicks();
        helper.runAfterDelay(10, () -> {
            try {
                require(helper, altar.ritualRunning() && altar.ritual().paid().equals(RitualCost.FREE),
                    "Creative checkpoint reported a paid charge");
            } catch (RuntimeException error) {
                removePlayer(helper, player);
                throw error;
            }
        });
        helper.runAfterDelay(duration + 3, () -> {
            try {
                require(helper, !altar.ritualRunning() && altar.ending() != null,
                    "Creative work did not resolve on normal ritual clock");
                check.run();
                helper.succeed();
            } finally {
                removePlayer(helper, player);
            }
        });
    }

    private static void emptyWallet(GameTestHelper helper, ServerPlayer player) {
        require(helper, AeEssence.balance(player) == 0 && player.experienceLevel == 0,
            "Creative action changed empty wallet");
    }

    private static void completeNow(GameTestHelper helper, ServerPlayer player) {
        try { helper.succeed(); } finally { removePlayer(helper, player); }
    }

    private static void removePlayer(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
