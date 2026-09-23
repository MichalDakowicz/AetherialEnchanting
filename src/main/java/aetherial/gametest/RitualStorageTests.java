package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.util.ProblemReporter;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AeOfferingPreparation;
import aetherial.enchant.InscriptionCost;
import aetherial.registry.AeBlocks;

/** A full room, because the promise is that reserved inventory actually lands on distinct pedestals. */
public final class RitualStorageTests {
    private static final BlockPos ALTAR = new BlockPos(5, 1, 5);
    private static final BlockPos STORAGE = ALTAR.offset(3, 0, 0);
    private static final BlockPos[] PEDESTALS = {
        ALTAR.offset(2, 0, 0), ALTAR.offset(-2, 0, 0),
        ALTAR.offset(0, 0, 2), ALTAR.offset(0, 0, -2)
    };

    private RitualStorageTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "ritual_storage_lands_exact_recipe_and_keeps_surplus",
            RitualStorageTests::lands);
        AeGameTest.register(event, "ritual_storage_shortage_launches_nothing",
            RitualStorageTests::shortage);
        AeGameTest.register(event, "ritual_storage_blocked_pedestals_keep_inventory",
            RitualStorageTests::blocked);
        AeGameTest.register(event, "ritual_storage_midflight_save_keeps_stock_and_destination",
            RitualStorageTests::roundTrips);
        AeGameTest.register(event, "ritual_storage_changed_destination_returns_stock",
            RitualStorageTests::changedDestination);
    }

    private static void lands(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack target = new ItemStack(Items.DIAMOND_SWORD);
        InscriptionCost.Ingredients needed = AeInscription.price(target, sharpness, 3,
            AeInscription.Source.CRAFT).ingredients();
        for (int slot = 0; slot < 4; slot++) {
            int count = count(needed, slot);
            if (count > 0) storage.insert(new ItemStack(RitualStorageBlockEntity.itemAt(slot), count + 1));
        }
        if (AeOfferingPreparation.prepare(helper.getLevel(), altar, target, sharpness, 3)
                != AeOfferingPreparation.Result.LAUNCHED || storage.flights().isEmpty()) {
            helper.fail(Component.literal("a stocked room launched no offering flights"));
        }
        if (storage.stored(0).getCount() != needed.lapis() + 1) {
            helper.fail(Component.literal("stock moved before the flight landed"));
        }
        int flights = storage.flights().size();
        if (AeOfferingPreparation.prepare(helper.getLevel(), altar, target, sharpness, 3)
                != AeOfferingPreparation.Result.IN_PROGRESS || storage.flights().size() != flights) {
            helper.fail(Component.literal("a second click reserved the same recipe twice"));
        }
        helper.runAfterDelay(60, () -> {
            if (!storage.flights().isEmpty() || !AeInscription.offerings(helper.getLevel(), altar).covers(needed)) {
                helper.fail(Component.literal("the required offerings did not land"));
            }
            for (int slot = 0; slot < 4; slot++) {
                if (count(needed, slot) > 0 && storage.stored(slot).getCount() != 1) {
                    helper.fail(Component.literal("surplus reagent was lost from slot " + slot));
                }
            }
            helper.succeed();
        });
    }

    private static void shortage(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack target = new ItemStack(Items.DIAMOND_SWORD);
        InscriptionCost.Ingredients needed = AeInscription.price(target, sharpness, 3,
            AeInscription.Source.CRAFT).ingredients();
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, needed.lapis()));
        if (AeOfferingPreparation.prepare(helper.getLevel(), altar, target, sharpness, 3)
                != AeOfferingPreparation.Result.INSUFFICIENT_STOCK || !storage.flights().isEmpty()
                || storage.stored(0).getCount() != needed.lapis()) {
            helper.fail(Component.literal("a partial supply was launched or consumed"));
        }
        helper.succeed();
    }

    private static void blocked(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack target = new ItemStack(Items.DIAMOND_SWORD);
        InscriptionCost.Ingredients needed = AeInscription.price(target, sharpness, 3,
            AeInscription.Source.CRAFT).ingredients();
        for (int slot = 0; slot < 4; slot++) {
            int count = count(needed, slot);
            if (count > 0) storage.insert(new ItemStack(RitualStorageBlockEntity.itemAt(slot), count));
        }
        for (BlockPos pos : PEDESTALS) {
            helper.getBlockEntity(pos, PedestalBlockEntity.class).setOffering(new ItemStack(Items.DIRT));
        }
        if (AeOfferingPreparation.prepare(helper.getLevel(), altar, target, sharpness, 3)
                != AeOfferingPreparation.Result.NO_FREE_PEDESTAL || !storage.flights().isEmpty()) {
            helper.fail(Component.literal("blocked pedestals took reserved reagents"));
        }
        helper.succeed();
    }

    private static void roundTrips(GameTestHelper helper) {
        RitualStorageBlockEntity source = new RitualStorageBlockEntity(helper.absolutePos(STORAGE),
            AeBlocks.RITUAL_STORAGE.get().defaultBlockState());
        source.insert(new ItemStack(Items.LAPIS_LAZULI, 10));
        source.launch(0, 4, helper.absolutePos(PEDESTALS[0]), helper.getLevel().getGameTime() + 2);
        CompoundTag saved = source.saveCustomOnly(helper.getLevel().registryAccess());
        RitualStorageBlockEntity loaded = new RitualStorageBlockEntity(helper.absolutePos(STORAGE),
            AeBlocks.RITUAL_STORAGE.get().defaultBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), saved));
        if (loaded.stored(0).getCount() != 10 || loaded.available(0) != 6
                || loaded.flights().size() != 1
                || !loaded.flights().getFirst().destination().equals(helper.absolutePos(PEDESTALS[0]))) {
            helper.fail(Component.literal("reloading a flight lost its stock or destination"));
        }
        helper.succeed();
    }

    private static void changedDestination(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper);
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        Holder<Enchantment> sharpness = sharpness(helper);
        ItemStack target = new ItemStack(Items.DIAMOND_SWORD);
        InscriptionCost.Ingredients needed = AeInscription.price(target, sharpness, 3,
            AeInscription.Source.CRAFT).ingredients();
        for (int slot = 0; slot < 4; slot++) {
            int count = count(needed, slot);
            if (count > 0) storage.insert(new ItemStack(RitualStorageBlockEntity.itemAt(slot), count));
        }
        if (AeOfferingPreparation.prepare(helper.getLevel(), altar, target, sharpness, 3)
                != AeOfferingPreparation.Result.LAUNCHED) {
            helper.fail(Component.literal("the flight did not start"));
        }
        // All four destinations become unusable during flight. The bin must still own every reagent.
        for (BlockPos pos : PEDESTALS) {
            helper.getBlockEntity(pos, PedestalBlockEntity.class).setOffering(new ItemStack(Items.DIRT));
        }
        helper.runAfterDelay(60, () -> {
            if (!storage.flights().isEmpty()) helper.fail(Component.literal("blocked flights never resolved"));
            for (int slot = 0; slot < 4; slot++) {
                if (count(needed, slot) > 0 && storage.stored(slot).getCount() != count(needed, slot)) {
                    helper.fail(Component.literal("a blocked flight lost slot " + slot));
                }
            }
            helper.succeed();
        });
    }

    private static AltarBlockEntity room(GameTestHelper helper) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        helper.setBlock(STORAGE, AeBlocks.RITUAL_STORAGE.get());
        for (BlockPos pos : PEDESTALS) helper.setBlock(pos, AeBlocks.PEDESTAL.get());
        return helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
    }

    private static Holder<Enchantment> sharpness(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.SHARPNESS);
    }

    private static int count(InscriptionCost.Ingredients ingredients, int slot) {
        return switch (slot) {
            case 0 -> ingredients.lapis();
            case 1 -> ingredients.amethyst();
            case 2 -> ingredients.diamonds();
            case 3 -> ingredients.tomes();
            default -> throw new IllegalArgumentException();
        };
    }
}
