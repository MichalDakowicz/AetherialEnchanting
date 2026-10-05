package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.block.RuneInscriberBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.registry.AeBlocks;
import aetherial.rune.AeRunes;

/** Stored stacks belong to the removed block entity, including removal paths that skip block loot. */
public final class StoredItemDropsTests {
    private static final BlockPos POS = new BlockPos(2, 1, 2);

    private StoredItemDropsTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "stored_items_drop_once_on_break_and_replacement", StoredItemDropsTests::breakAndReplace);
        AeGameTest.register(event, "all_container_storage_drops_every_owned_stack", StoredItemDropsTests::containers);
        AeGameTest.register(event, "stored_items_follow_native_block_drop_gamerule", StoredItemDropsTests::blockDropsRule);
        AeGameTest.register(event, "pedestal_offering_survives_explosion", StoredItemDropsTests::explosion);
    }

    private static void breakAndReplace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(POS);

        helper.setBlock(POS, AeBlocks.ALTAR.get());
        AltarBlockEntity altar = helper.getBlockEntity(POS, AltarBlockEntity.class);
        altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND, 3));
        altar.lapisContainer().setItem(0, new ItemStack(Items.LAPIS_LAZULI, 11));
        level.destroyBlock(absolute, true);
        assertDropped(helper, Items.DIAMOND, 3);
        assertDropped(helper, Items.LAPIS_LAZULI, 11);

        helper.setBlock(POS, AeBlocks.PEDESTAL.get());
        helper.getBlockEntity(POS, PedestalBlockEntity.class).setOffering(new ItemStack(Items.EMERALD, 7));
        level.setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        assertDropped(helper, Items.EMERALD, 7);

        helper.setBlock(POS, AeBlocks.RUNE_INSCRIBER.get());
        RuneInscriberBlockEntity inscriber = helper.getBlockEntity(POS, RuneInscriberBlockEntity.class);
        inscriber.inputs().setItem(0, new ItemStack(Items.IRON_SWORD));
        inscriber.inputs().setItem(1, new ItemStack(Items.AMETHYST_SHARD, 12));
        level.destroyBlock(absolute, true);
        assertDropped(helper, Items.IRON_SWORD, 1);
        assertDropped(helper, Items.AMETHYST_SHARD, 12);
        helper.succeed();
    }

    private static void containers(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(POS);

        helper.setBlock(POS, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity books = helper.getBlockEntity(POS, BookStorageBlockEntity.class);
        books.insert(new ItemStack(Items.BOOK, 64));
        books.insert(new ItemStack(Items.BOOK, 37));
        level.setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        assertDropped(helper, Items.BOOK, 101);

        helper.setBlock(POS, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity stock = helper.getBlockEntity(POS, RitualStorageBlockEntity.class);
        stock.insert(new ItemStack(Items.LAPIS_LAZULI, 17));
        stock.launch(0, 3, absolute.east(), level.getGameTime());
        level.setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        assertDropped(helper, Items.LAPIS_LAZULI, 17);

        helper.setBlock(POS, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(POS, ShelfBlockEntity.class);
        var sharpness = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        ItemStack book = AeRunes.carrier(sharpness, 1);
        Item expectedBookItem = book.getItem();
        shelf.inventory().setItem(0, book);
        if (shelf.inventory().getItem(0).isEmpty()) helper.fail("Shelf rejected the book fixture");
        level.setBlock(absolute, Blocks.AIR.defaultBlockState(), 3);
        assertDropped(helper, expectedBookItem, 1);
        helper.succeed();
    }

    private static void blockDropsRule(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        var rules = level.getGameRules();
        boolean previous = rules.get(GameRules.BLOCK_DROPS);
        try {
            rules.set(GameRules.BLOCK_DROPS, false, level.getServer());
            helper.setBlock(POS, AeBlocks.PEDESTAL.get());
            helper.getBlockEntity(POS, PedestalBlockEntity.class).setOffering(new ItemStack(Items.EMERALD, 9));
            level.destroyBlock(helper.absolutePos(POS), true);
            assertDropped(helper, Items.EMERALD, 9);
            assertDropped(helper, AeBlocks.PEDESTAL.get().asItem(), 0);
        } finally {
            rules.set(GameRules.BLOCK_DROPS, previous, level.getServer());
        }
        helper.succeed();
    }

    private static void explosion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        helper.setBlock(POS, AeBlocks.PEDESTAL.get());
        helper.getBlockEntity(POS, PedestalBlockEntity.class).setOffering(new ItemStack(Items.EMERALD, 19));
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(POS));
        level.explode(null, center.x, center.y, center.z, 4.0F, Level.ExplosionInteraction.BLOCK);
        if (!helper.getBlockState(POS).isAir()) helper.fail("Explosion fixture did not remove the pedestal");
        assertDropped(helper, Items.EMERALD, 19);
        helper.succeed();
    }

    private static void assertDropped(GameTestHelper helper, Item item, int expected) {
        BlockPos absolute = helper.absolutePos(POS);
        int actual = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(absolute),
                entity -> entity.getItem().is(item)).stream()
            .mapToInt(entity -> entity.getItem().getCount())
            .sum();
        if (actual != expected) helper.fail(item + " dropped " + actual + " items; expected " + expected);
    }
}
