package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;

public final class PowderstepTests {
    private PowderstepTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "powderstep_matches_leather_boot_powder_snow_collision",
            PowderstepTests::collision);
        AeGameTest.register(event, "powderstep_requires_worn_boots_and_stays_standard_altar_only",
            PowderstepTests::definitionAndEquipment);
    }

    private static void collision(GameTestHelper helper) {
        BlockPos snow = helper.absolutePos(new BlockPos(0, 1, 0));
        helper.getLevel().setBlock(snow, Blocks.POWDER_SNOW.defaultBlockState(), 3);
        BlockState state = helper.getLevel().getBlockState(snow);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(snow.getX() + 0.5, snow.getY() + 1.0, snow.getZ() + 0.5);
        player.fallDistance = 0;

        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        checkWalks(helper, state, snow, player, false, "ordinary iron boots");

        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
        checkWalks(helper, state, snow, player, true, "vanilla leather boots");
        player.setShiftKeyDown(true);
        check(helper, state.getCollisionShape(helper.getLevel(), snow, CollisionContext.of(player)).isEmpty(),
            "leather boots did not allow vanilla crouch descent");
        player.setShiftKeyDown(false);

        Holder<Enchantment> enchantment = enchantment(helper);
        for (Item item : new Item[] {Items.IRON_BOOTS, Items.DIAMOND_BOOTS,
                Items.NETHERITE_BOOTS}) {
            ItemStack boots = new ItemStack(item);
            boots.enchant(enchantment, 1);
            player.setItemSlot(EquipmentSlot.FEET, boots);
            checkWalks(helper, state, snow, player, true, item.toString());
            player.setShiftKeyDown(true);
            check(helper, state.getCollisionShape(helper.getLevel(), snow, CollisionContext.of(player)).isEmpty(),
                "Powderstep blocked crouch descent on " + item);
            player.setShiftKeyDown(false);
        }

        helper.succeed();
    }

    private static void definitionAndEquipment(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        var access = helper.getLevel().registryAccess();
        check(helper, enchantment.value().getMaxLevel() == 1, "Powderstep lost its single level");
        check(helper, !AeEnchantmentProfile.isAetherial(enchantment)
            && !AeEnchantmentProfile.isRune(enchantment)
            && !AeBacklash.canBacklash(access, enchantment, 1),
            "Powderstep lost Standard Book or no-backlash classification");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Powderstep entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.FEET)
            && !enchantment.value().matchingSlot(EquipmentSlot.MAINHAND)
            && !enchantment.value().matchingSlot(EquipmentSlot.HEAD)
            && !enchantment.value().matchingSlot(EquipmentSlot.CHEST)
            && !enchantment.value().matchingSlot(EquipmentSlot.LEGS),
            "Powderstep slot definition is not feet only");
        check(helper, new ItemStack(Items.LEATHER_BOOTS).supportsEnchantment(enchantment)
            && new ItemStack(Items.IRON_BOOTS).supportsEnchantment(enchantment)
            && new ItemStack(Items.DIAMOND_BOOTS).supportsEnchantment(enchantment)
            && !new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(enchantment),
            "Powderstep equipment support is not boots only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
            .is(Items.ENCHANTED_BOOK), "Powderstep did not create a standard enchanted book");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        boots.enchant(enchantment, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, boots);
        check(helper, !PowderSnowBlock.canEntityWalkOnPowderSnow(player),
            "Powderstep on held boots gave powder-snow support");
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.FEET, boots);
        check(helper, PowderSnowBlock.canEntityWalkOnPowderSnow(player),
            "Worn Powderstep boots did not give powder-snow support");
        check(helper, player.canFreeze(), "Powderstep added freezing immunity to diamond boots");
        player.invulnerableTime = 0;
        float before = player.getHealth();
        player.hurtServer(helper.getLevel(), player.damageSources().freeze(), 2);
        check(helper, player.getHealth() < before, "Powderstep prevented freezing damage");
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.POWDERSTEP);
    }

    private static void checkWalks(GameTestHelper helper, BlockState state, BlockPos snow, Player player,
                                   boolean expected, String caseName) {
        check(helper, PowderSnowBlock.canEntityWalkOnPowderSnow(player) == expected,
            caseName + " had the wrong vanilla powder-snow eligibility");
        check(helper, (!state.getCollisionShape(helper.getLevel(), snow, CollisionContext.of(player)).isEmpty()) == expected,
            caseName + " had the wrong powder-snow collision shape");
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
