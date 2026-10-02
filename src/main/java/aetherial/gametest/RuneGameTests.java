package aetherial.gametest;

import java.util.List;
import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.util.ProblemReporter;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.artifact.AeArtifacts;
import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AePhantomMantle;
import aetherial.enchant.InscriptionCost;
import aetherial.extract.AeExtraction;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.library.AeLibrary;
import aetherial.menu.AltarMenu;
import aetherial.menu.RuneLayout;
import aetherial.menu.RuneMenu;
import aetherial.registry.AeBlocks;
import aetherial.registry.AeItems;
import aetherial.ritual.ExtractionRite;
import aetherial.rune.AeRuneApplication;
import aetherial.rune.AeRunes;

/** Physical carriers and their payments are exercised against the running registry and actual containers. */
public final class RuneGameTests {
    private static final BlockPos ALTAR = new BlockPos(5, 1, 5);
    private static final BlockPos[] PEDESTALS = {
        ALTAR.offset(2, 0, 0), ALTAR.offset(-2, 0, 0), ALTAR.offset(0, 0, 2),
        ALTAR.offset(0, 0, -2), ALTAR.offset(2, 0, 2), ALTAR.offset(-2, 0, -2)
    };

    private RuneGameTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "runes_share_one_carrier_and_remain_inert", RuneGameTests::carriers);
        AeGameTest.register(event, "rune_inscriber_slots_fit_and_shift_click_routes_carriers", RuneGameTests::menu);
        AeGameTest.register(event, "rune_inscriber_collision_matches_workstation", RuneGameTests::shape);
        AeGameTest.register(event, "rune_preparation_pays_artifact_once", RuneGameTests::preparation);
        AeGameTest.register(event, "rune_application_consumes_one_carrier_and_exact_currency", RuneGameTests::application);
        AeGameTest.register(event, "rune_application_refusal_preserves_item_currency_and_carrier", RuneGameTests::refusal);
        AeGameTest.register(event, "phantom_rune_shelf_transfer_preserves_wing_wear", RuneGameTests::mantleTransfer);
        AeGameTest.register(event, "mixed_extraction_uses_the_correct_blank_carriers", RuneGameTests::extraction);
        AeGameTest.register(event, "upper_artifact_gate_is_paid_only_when_crossed", RuneGameTests::upperGate);
        AeGameTest.register(event, "rune_and_artifact_stock_survive_menu_wire", RuneGameTests::wire);
        AeGameTest.register(event, "anvil_cannot_create_gated_levels_or_apply_rune_powers", RuneGameTests::anvil);
    }

    private static void menu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, AeBlocks.RUNE_INSCRIBER.get());
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        RuneMenu menu = new RuneMenu(0, player.getInventory(), helper.absolutePos(pos));
        require(helper, menu.slots.size() == 38 && RuneLayout.WIDTH <= 320 && RuneLayout.HEIGHT <= 240,
            "workstation lost slots or exceeded the minimum GUI");
        for (var slot : menu.slots) {
            require(helper, slot.x >= 1 && slot.y >= 1 && slot.x + 17 < RuneLayout.WIDTH
                && slot.y + 17 < RuneLayout.HEIGHT, "slot escaped the visible panel");
        }
        require(helper, menu.slots.get(2).y > RuneLayout.INVENTORY_LABEL_Y + 9
            && menu.slots.get(29).y == RuneLayout.INVENTORY_Y + 58
            && RuneLayout.STATUS_Y + RuneLayout.STATUS_LINES * 9 < RuneLayout.APPLY_Y,
            "inventory, hotbar or wrapped refusal overlaps a label/control");
        ItemStack rune = AeRunes.create(holder(helper, AeEnchantments.STASIS), 1);
        player.getInventory().setItem(0, rune);
        player.getInventory().setItem(1, new ItemStack(Items.DIAMOND_CHESTPLATE));
        require(helper, !menu.quickMoveStack(player, 29).isEmpty() && AeRunes.isPrepared(menu.rune())
            && menu.target().isEmpty(), "shift-click routed the rune into the equipment slot");
        require(helper, !menu.quickMoveStack(player, 30).isEmpty() && menu.target().is(Items.DIAMOND_CHESTPLATE),
            "shift-click did not accept equipment");
        require(helper, !menu.slots.get(0).mayPlace(menu.rune())
            && !menu.slots.get(0).mayPlace(new ItemStack(Items.ENCHANTED_BOOK))
            && !menu.slots.get(1).mayPlace(new ItemStack(Items.DIAMOND_CHESTPLATE)),
            "visible input rules disagree with their labels");
        require(helper, !menu.quickMoveStack(player, 0).isEmpty() && !menu.quickMoveStack(player, 1).isEmpty()
            && menu.target().isEmpty() && menu.rune().isEmpty(), "shift-click did not return both physical inputs");
        helper.succeed();
    }

    private static void shape(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        var state = AeBlocks.RUNE_INSCRIBER.get().defaultBlockState();
        helper.setBlock(pos, state);
        var collision = state.getCollisionShape(helper.getLevel(), helper.absolutePos(pos));
        require(helper, !state.canOcclude()
            && !Shapes.joinIsNotEmpty(collision, Block.box(0, 0, 0, 1, 16, 1), BooleanOp.AND)
            && !Shapes.joinIsNotEmpty(collision, Block.box(0, 14, 0, 16, 16, 16), BooleanOp.AND)
            && Shapes.joinIsNotEmpty(collision, Block.box(4, 4, 4, 12, 8, 12), BooleanOp.AND)
            && Shapes.joinIsNotEmpty(collision, Block.box(2, 12, 2, 14, 14, 14), BooleanOp.AND),
            "workstation retained invisible cube collision or lost its pillar/tablet");
        helper.succeed();
    }

    private static void carriers(GameTestHelper helper) {
        for (var key : List.of(AeEnchantments.PHANTOM_MANTLE, AeEnchantments.STASIS, AeEnchantments.AIM_ASSIST,
                AeEnchantments.SOULBOUND, AeEnchantments.RENEWAL)) {
            ItemStack rune = AeRunes.create(holder(helper, key), 1);
            if (key.equals(AeEnchantments.PHANTOM_MANTLE)) AePhantomMantle.bind(rune, 83);
            AeIntegrityGrant.ensureFor(helper.getLevel().registryAccess(), rune);
            require(helper, AeRunes.isPrepared(rune) && rune.is(AeItems.RUNE.get())
                && rune.getMaxStackSize() == 1 && !AeIntegrity.hasPool(rune) && !AePhantomMantle.canGlide(rune),
                "rune cargo became active or stacked");
        }
        require(helper, AeRunes.carrier(holder(helper, AeEnchantments.RICOCHET), 1).is(Items.ENCHANTED_BOOK),
            "Ricochet lost its book carrier");
        helper.succeed();
    }

    private static void preparation(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        var power = holder(helper, AeEnchantments.STASIS);
        ItemStack blank = new ItemStack(AeItems.RUNE.get());
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);
        var price = AeInscription.price(blank, power, 1, AeInscription.Source.CRAFT);
        offerings(helper, price, null, ItemStack.EMPTY);
        var absent = AeInscription.perform(helper.getLevel(), altar, purse, blank, power, 1, AeInscription.Source.CRAFT);
        require(helper, absent.verdict() == AeInscription.Verdict.NEEDS_ARTIFACT && purse.spentNothing()
            && AeInscription.offerings(helper.getLevel(), altar).covers(price.ingredients()) && AeRunes.isBlank(blank),
            "missing artifact preparation changed inputs: " + absent.verdict());
        offerings(helper, price, "still_hourglass", ItemStack.EMPTY);
        var result = AeInscription.perform(helper.getLevel(), altar, purse, blank, power, 1, AeInscription.Source.CRAFT);
        require(helper, result.succeeded() && AeRunes.isPrepared(result.output())
            && result.output().getMaxStackSize() == 1
            && AeInscription.offerings(helper.getLevel(), altar).artifacts().getOrDefault("still_hourglass", 0) == 0
            && purse.essenceSpent() == price.essence() && purse.experienceSpent() == price.experience(),
            "preparation did not consume exact artifact and currency: " + result.verdict());
        require(helper, AeInscription.verdict(helper.getLevel(), altar, purse, new ItemStack(Items.BOOK), power, 1,
            AeInscription.Source.CRAFT) == AeInscription.Verdict.NEEDS_RUNE_CARRIER, "rune power was written to a book");
        require(helper, AeInscription.verdict(helper.getLevel(), altar, purse, new ItemStack(Items.DIAMOND_CHESTPLATE),
            power, 1, AeInscription.Source.CRAFT) == AeInscription.Verdict.NEEDS_RUNE_CARRIER,
            "direct equipment inscription bypassed the Rune Inscriber");
        helper.succeed();
    }

    private static void application(GameTestHelper helper) {
        var power = holder(helper, AeEnchantments.STASIS);
        ItemStack rune = AeRunes.create(power, 1);
        ItemStack target = new ItemStack(Items.DIAMOND_CHESTPLATE);
        TestPurse purse = new TestPurse(10_000, 10_000);
        var price = AeRuneApplication.price(rune);
        var result = AeRuneApplication.apply(helper.getLevel().registryAccess(), target, rune, purse);
        require(helper, result.succeeded() && rune.isEmpty() && target.getEnchantments().isEmpty()
            && result.output().getEnchantments().getLevel(power) == 1 && AeIntegrity.hasPool(result.output())
            && purse.essenceSpent() == price.essence() && purse.experienceSpent() == price.experience(),
            "physical application or currency was wrong: " + result.verdict());
        helper.succeed();
    }

    private static void refusal(GameTestHelper helper) {
        var power = holder(helper, AeEnchantments.STASIS);
        ItemStack rune = AeRunes.create(power, 1);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        TestPurse purse = new TestPurse(10_000, 10_000);
        var refused = AeRuneApplication.apply(helper.getLevel().registryAccess(), boots, rune, purse);
        require(helper, refused.verdict() == AeRuneApplication.Verdict.UNSUPPORTED && rune.getCount() == 1
            && purse.spentNothing() && boots.getEnchantments().isEmpty(), "unsupported application was not free");
        TestPurse empty = new TestPurse(0, 0);
        var unpaid = AeRuneApplication.apply(helper.getLevel().registryAccess(), new ItemStack(Items.ELYTRA), rune, empty);
        require(helper, unpaid.verdict() == AeRuneApplication.Verdict.NEEDS_CURRENCY && rune.getCount() == 1
            && empty.spentNothing(), "unpaid application consumed its rune");
        helper.succeed();
    }

    private static void mantleTransfer(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        var power = holder(helper, AeEnchantments.PHANTOM_MANTLE);
        ItemStack wings = new ItemStack(Items.ELYTRA);
        wings.setDamageValue(137);
        ItemStack blank = new ItemStack(AeItems.RUNE.get());
        offerings(helper, AeInscription.price(blank, power, 1, AeInscription.Source.CRAFT), "skybound_heart", wings);
        var result = AeInscription.perform(helper.getLevel(), altar, new TestPurse(1_000_000, 1_000_000), blank,
            power, 1, AeInscription.Source.CRAFT);
        require(helper, result.succeeded() && AePhantomMantle.wear(result.output()) == 137
            && AeInscription.offerings(helper.getLevel(), altar).elytra() == 0,
            "physical wings were not captured: " + result.verdict());
        BlockPos shelfPos = ALTAR.offset(0, 0, 3);
        helper.setBlock(shelfPos, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(shelfPos, ShelfBlockEntity.class);
        require(helper, shelf.file(result.output()), "prepared mantle rune would not file");
        var saved = shelf.saveCustomOnly(helper.getLevel().registryAccess());
        shelf.clearContent();
        shelf.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        ItemStack withdrawn = shelf.takeBook(AeLibrary.entryOf(power, 1));
        require(helper, AeRunes.isPrepared(withdrawn) && AePhantomMantle.wear(withdrawn) == 137
            && shelf.library().isEmpty(), "shelf changed or copied the rune");
        var applied = AeRuneApplication.apply(helper.getLevel().registryAccess(), new ItemStack(Items.DIAMOND_CHESTPLATE),
            withdrawn, new TestPurse(10_000, 10_000));
        require(helper, applied.succeeded() && withdrawn.isEmpty() && AePhantomMantle.wear(applied.output()) == 137
            && AePhantomMantle.canGlide(applied.output()), "workstation lost bonded wing wear");
        ItemStack legacy = EnchantmentHelper.createBook(new net.minecraft.world.item.enchantment.EnchantmentInstance(power, 1));
        AePhantomMantle.bind(legacy, 231);
        require(helper, AePhantomMantle.wear(AeRunes.convertLegacy(legacy)) == 231,
            "legacy conversion changed wing wear");
        helper.succeed();
    }

    private static void extraction(GameTestHelper helper) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, AeBlocks.ALTAR.get());
        helper.setBlock(at.offset(2, 0, 0), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(3, 0, 0), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(2, 0, 1), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(3, 0, 1), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(0, 0, 2), AeBlocks.SHELF.get());
        BlockPos storageAt = at.offset(0, 0, 3);
        helper.setBlock(storageAt, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity storage = helper.getBlockEntity(storageAt, BookStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.BOOK, 2));
        var mantle = holder(helper, AeEnchantments.PHANTOM_MANTLE);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(mantle, 1);
        chest.enchant(holder(helper, Enchantments.PROTECTION), 2);
        AePhantomMantle.bind(chest, 91);
        AltarBlockEntity altar = helper.getBlockEntity(at, AltarBlockEntity.class);
        altar.itemContainer().setItem(0, chest);
        var chosen = AeExtraction.candidates(chest);
        TestPurse purse = new TestPurse(10_000, 10_000);
        require(helper, !AeExtraction.verdict(helper.getLevel(), altar, purse, chest, chosen).allowed()
            && storage.count() == 2, "ordinary books substituted for a blank rune");
        storage.insert(new ItemStack(AeItems.RUNE.get(), 2));
        var verdict = AeExtraction.verdict(helper.getLevel(), altar, purse, chest, chosen);
        require(helper, verdict.allowed(), "mixed carrier extraction was refused: " + verdict);
        var result = new ExtractionRite(chosen).complete(helper.getLevel(), altar, null);
        long runes = result.handOver().stream().filter(AeRunes::isPrepared).count();
        long books = result.handOver().stream().filter(stack -> stack.is(Items.ENCHANTED_BOOK)).count();
        ItemStack extracted = result.handOver().stream().filter(AeRunes::isPrepared).findFirst().orElse(ItemStack.EMPTY);
        require(helper, runes == 1 && books == 1 && AePhantomMantle.wear(extracted) == 91
            && chest.getEnchantments().isEmpty() && storage.count() == 1 && storage.count(AeItems.RUNE.get()) == 1,
            "mixed extraction copied, lost, or used the wrong carrier");
        helper.succeed();
    }

    private static void upperGate(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        var power = holder(helper, AeEnchantments.LONGREACH);
        ItemStack pick = new ItemStack(Items.DIAMOND_HELMET);
        pick.enchant(power, 2);
        var cost = AeInscription.price(pick, power, 3, AeInscription.Source.CRAFT);
        offerings(helper, cost, null, ItemStack.EMPTY);
        TestPurse purse = new TestPurse(1_000_000, 1_000_000);
        require(helper, AeInscription.perform(helper.getLevel(), altar, purse, pick, power, 3, AeInscription.Source.CRAFT)
            .verdict() == AeInscription.Verdict.NEEDS_ARTIFACT && purse.spentNothing(), "upper gate was bypassed");
        offerings(helper, cost, "horizon_dial", ItemStack.EMPTY);
        var raised = AeInscription.perform(helper.getLevel(), altar, purse, pick, power, 3, AeInscription.Source.CRAFT);
        require(helper, raised.succeeded(), "upper gate did not accept its artifact: " + raised.verdict());
        BlockPos shelfPos = ALTAR.offset(0, 0, 3);
        helper.setBlock(shelfPos, AeBlocks.SHELF.get());
        helper.getBlockEntity(shelfPos, ShelfBlockEntity.class).file(AeRunes.carrier(power, 3));
        altar.invalidateSurvey();
        offerings(helper, new InscriptionCost.Price(0, 0, new InscriptionCost.Ingredients(0, 0, 0, 0)), null, ItemStack.EMPTY);
        var moved = AeInscription.perform(helper.getLevel(), altar, purse, new ItemStack(Items.DIAMOND_HELMET),
            power, 3, AeInscription.Source.LIBRARY);
        require(helper, moved.succeeded() && altar.library(helper.getLevel()).isEmpty(),
            "paid upper carrier transfer charged another artifact or copied the book: " + moved.verdict());
        helper.succeed();
    }

    private static void wire(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        BlockPos stockPos = ALTAR.offset(0, 0, -3);
        helper.setBlock(stockPos, AeBlocks.BOOK_STORAGE.get());
        var storage = helper.getBlockEntity(stockPos, BookStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.BOOK, 4));
        storage.insert(new ItemStack(AeItems.RUNE.get(), 7));
        helper.getBlockEntity(PEDESTALS[0], PedestalBlockEntity.class)
            .setOffering(new ItemStack(AeArtifacts.item("still_hourglass"), 2));
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menu = (AltarMenu) altar.createMenu(1, player.getInventory(), player);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            altar.writeClientSideData(menu, buffer);
            AltarMenu received = new AltarMenu(2, player.getInventory(), buffer);
            require(helper, received.blankBooks() == 4 && received.blankRunes() == 7
                && received.offerings().artifacts().getOrDefault("still_hourglass", 0) == 2
                && buffer.readableBytes() == 0, "carrier and artifact stocks lost their wire boundary");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    private static void anvil(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var reach = holder(helper, AeEnchantments.LONGREACH);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(reach, 2);
        ItemStack lower = AeRunes.carrier(reach, 2);
        var gate = new AnvilUpdateEvent(helmet, lower, null, helmet.copy(), 1, 1, player);
        NeoForge.EVENT_BUS.post(gate);
        require(helper, gate.isCanceled(), "two lower copies created an unpaid upper artifact level");
        var transfer = new AnvilUpdateEvent(new ItemStack(Items.DIAMOND_HELMET), AeRunes.carrier(reach, 3), null,
            helmet.copy(), 1, 1, player);
        NeoForge.EVENT_BUS.post(transfer);
        require(helper, !transfer.isCanceled(), "paid book transfer charged its artifact again");
        var stasis = holder(helper, AeEnchantments.STASIS);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(stasis, 1);
        ItemStack legacy = EnchantmentHelper.createBook(new net.minecraft.world.item.enchantment.EnchantmentInstance(stasis, 2));
        var rune = new AnvilUpdateEvent(chest, legacy, null, chest.copy(), 1, 1, player);
        NeoForge.EVENT_BUS.post(rune);
        require(helper, rune.isCanceled(), "legacy book upgraded a Rune power outside its workstation");
        var repair = new AnvilUpdateEvent(chest, new ItemStack(Items.DIAMOND), null, chest.copy(), 1, 1, player);
        NeoForge.EVENT_BUS.post(repair);
        require(helper, !repair.isCanceled(), "ordinary repair of rune-bearing equipment was blocked");
        helper.succeed();
    }

    private static AltarBlockEntity room(GameTestHelper helper) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        for (BlockPos pos : PEDESTALS) helper.setBlock(pos, AeBlocks.PEDESTAL.get());
        helper.setBlock(ALTAR.offset(-2, 0, 2), AeBlocks.BRAZIER.get());
        return helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
    }

    private static void offerings(GameTestHelper helper, InscriptionCost.Price price, String artifact, ItemStack wings) {
        for (BlockPos pos : PEDESTALS) helper.getBlockEntity(pos, PedestalBlockEntity.class).setOffering(ItemStack.EMPTY);
        var items = new net.minecraft.world.item.Item[] { Items.LAPIS_LAZULI, Items.AMETHYST_SHARD,
            Items.DIAMOND, AeItems.AETHERIAL_TOME.get() };
        int[] counts = {price.ingredients().lapis(), price.ingredients().amethyst(), price.ingredients().diamonds(),
            price.ingredients().tomes()};
        int slot = 0;
        for (int i = 0; i < counts.length; i++) if (counts[i] > 0) {
            helper.getBlockEntity(PEDESTALS[slot++], PedestalBlockEntity.class).setOffering(new ItemStack(items[i], counts[i]));
        }
        if (artifact != null) helper.getBlockEntity(PEDESTALS[slot++], PedestalBlockEntity.class)
            .setOffering(new ItemStack(AeArtifacts.item(artifact)));
        if (!wings.isEmpty()) helper.getBlockEntity(PEDESTALS[slot], PedestalBlockEntity.class).setOffering(wings);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static void require(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
