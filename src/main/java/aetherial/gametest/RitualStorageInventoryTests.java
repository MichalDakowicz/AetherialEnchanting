package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.RitualStorageBlockEntity;
import aetherial.registry.AeBlocks;

/** Focused coverage for the physical inventory and the category-level compatibility view. */
public final class RitualStorageInventoryTests {
    private static final BlockPos STORAGE = new BlockPos(5, 1, 5);
    private static final BlockPos DESTINATION = STORAGE.offset(2, 0, 0);

    private RitualStorageInventoryTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "ritual_storage_holds_four_stacks_per_category",
            RitualStorageInventoryTests::holdsFourStacks);
        AeGameTest.register(event, "ritual_storage_categories_keep_item_components_together",
            RitualStorageInventoryTests::keepsComponentsTogether);
        AeGameTest.register(event, "ritual_storage_container_operations_respect_flights",
            RitualStorageInventoryTests::protectsFlights);
        AeGameTest.register(event, "ritual_storage_inventory_and_flights_round_trip",
            RitualStorageInventoryTests::roundTrips);
        AeGameTest.register(event, "ritual_storage_migrates_legacy_category_stacks",
            RitualStorageInventoryTests::migratesLegacy);
        AeGameTest.register(event, "ritual_storage_drops_every_physical_stack",
            RitualStorageInventoryTests::dropsEveryStack);
    }

    private static void holdsFourStacks(GameTestHelper helper) {
        RitualStorageBlockEntity storage = storage(helper);
        for (int index = 0; index < RitualStorageBlockEntity.SLOTS_PER_CATEGORY; index++) {
            if (storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64)) != 64) {
                helper.fail(Component.literal("a full lapis stack was refused before the category filled"));
            }
        }
        if (storage.getContainerSize() != 16 || storage.storedCount(0) != 256 || storage.available(0) != 256) {
            helper.fail(Component.literal("four physical stacks did not contribute to the category total"));
        }
        for (int slot = 0; slot < RitualStorageBlockEntity.SLOTS_PER_CATEGORY; slot++) {
            if (storage.getItem(slot).getCount() != 64) {
                helper.fail(Component.literal("lapis was not spread across four physical slots"));
            }
        }
        if (storage.insert(new ItemStack(Items.LAPIS_LAZULI, 1)) != 0) {
            helper.fail(Component.literal("a fifth full stack fit in the category"));
        }
        ItemStack view = storage.storedAt(0);
        view.shrink(view.getCount());
        if (storage.storedCount(0) != 256) {
            helper.fail(Component.literal("reading a physical-slot snapshot exposed its mutable stored stack"));
        }
        helper.succeed();
    }

    private static void keepsComponentsTogether(GameTestHelper helper) {
        RitualStorageBlockEntity storage = storage(helper);
        ItemStack named = new ItemStack(Items.LAPIS_LAZULI, 16);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("marked lapis"));
        if (storage.insert(named) != 16 || storage.insert(new ItemStack(Items.LAPIS_LAZULI, 1)) != 0
                || storage.insert(named.copyWithCount(16)) != 16
                || !ItemStack.isSameItemSameComponents(storage.getItem(0), storage.getItem(1))) {
            helper.fail(Component.literal("the category mixed stacks with different item components"));
        }
        helper.succeed();
    }

    private static void protectsFlights(GameTestHelper helper) {
        RitualStorageBlockEntity storage = storage(helper);
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.launch(0, 80, helper.absolutePos(DESTINATION), helper.getLevel().getGameTime() + 2);
        if (storage.available(0) != 48 || storage.availableInPhysicalSlot(0) != 0
                || storage.availableInPhysicalSlot(1) != 48
                || !storage.removeItem(0, 64).isEmpty()
                || storage.removeItem(1, 64).getCount() != 48
                || !storage.removeItemNoUpdate(0).isEmpty()) {
            helper.fail(Component.literal("Container extraction took stock reserved for a flight"));
        }
        storage.clearContent();
        if (storage.storedCount(0) != 80 || storage.available(0) != 0
                || storage.flights().size() != 1) {
            helper.fail(Component.literal("clearing the Container erased in-flight stock"));
        }
        helper.succeed();
    }

    private static void roundTrips(GameTestHelper helper) {
        RitualStorageBlockEntity source = storage(helper);
        ItemStack marked = new ItemStack(Items.LAPIS_LAZULI, 64);
        marked.set(DataComponents.CUSTOM_NAME, Component.literal("flight cargo"));
        source.insert(marked);
        source.insert(marked.copyWithCount(64));
        source.insert(marked.copyWithCount(15));
        source.launch(0, 80, helper.absolutePos(DESTINATION), helper.getLevel().getGameTime() + 2);

        CompoundTag saved = source.saveCustomOnly(helper.getLevel().registryAccess());
        RitualStorageBlockEntity loaded = storage(helper);
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), saved));
        if (loaded.storedCount(0) != 143 || loaded.available(0) != 63
                || loaded.storedAt(0).getCount() != 64 || loaded.storedAt(1).getCount() != 64
                || loaded.storedAt(2).getCount() != 15 || loaded.availableInPhysicalSlot(0) != 0
                || loaded.availableInPhysicalSlot(1) != 48 || loaded.availableInPhysicalSlot(2) != 15
                || !ItemStack.isSameItemSameComponents(loaded.storedAt(0), marked)
                || loaded.flights().size() != 1
                || !loaded.flights().getFirst().destination().equals(helper.absolutePos(DESTINATION))) {
            helper.fail(Component.literal("saving and loading lost physical stock or flight reservations"));
        }
        helper.succeed();
    }

    private static void migratesLegacy(GameTestHelper helper) {
        TagValueOutput legacy = TagValueOutput.createWithContext(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        legacy.store("stored_0", ItemStack.CODEC, new ItemStack(Items.LAPIS_LAZULI, 10));
        legacy.store("stored_3", ItemStack.CODEC,
            new ItemStack(RitualStorageBlockEntity.itemAt(3), 1));
        legacy.putInt("flights", 1);
        legacy.putInt("flight_slot_0", 0);
        legacy.putInt("flight_count_0", 4);
        legacy.putLong("flight_dest_0", helper.absolutePos(DESTINATION).asLong());
        legacy.putLong("flight_start_0", helper.getLevel().getGameTime() + 2);

        RitualStorageBlockEntity loaded = storage(helper);
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), legacy.buildResult()));
        if (loaded.storedCount(0) != 10 || loaded.storedAt(0).getCount() != 10
                || loaded.storedAt(1).getCount() != 0 || loaded.storedCount(3) != 1
                || loaded.available(0) != 6 || loaded.availableInPhysicalSlot(0) != 6
                || loaded.flights().size() != 1
                || !loaded.flights().getFirst().destination().equals(helper.absolutePos(DESTINATION))) {
            helper.fail(Component.literal("legacy category stacks or flights did not migrate"));
        }
        helper.succeed();
    }

    private static void dropsEveryStack(GameTestHelper helper) {
        RitualStorageBlockEntity storage = storage(helper);
        for (int index = 0; index < RitualStorageBlockEntity.SLOTS_PER_CATEGORY; index++) {
            storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        }
        storage.launch(0, 96, helper.absolutePos(DESTINATION), helper.getLevel().getGameTime() + 2);
        int dropped = storage.drops().stream().mapToInt(ItemStack::getCount).sum();
        if (storage.drops().size() != 4 || dropped != 256) {
            helper.fail(Component.literal("breaking storage would omit physical or reserved stock"));
        }
        helper.succeed();
    }

    private static RitualStorageBlockEntity storage(GameTestHelper helper) {
        return new RitualStorageBlockEntity(helper.absolutePos(STORAGE),
            AeBlocks.RITUAL_STORAGE.get().defaultBlockState());
    }
}
