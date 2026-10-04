package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeClearstrikeTargeting;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;

/** Exercises the same targeting helper used by the client hook against real world blocks and entities. */
public final class ClearstrikeTests {
    private static final BlockPos FOLIAGE = new BlockPos(0, 3, 0);
    private static final BlockPos NEAR_TARGET = new BlockPos(0, 4, 0);

    private ClearstrikeTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "clearstrike_standard_altar_book_on_swords_and_axes", ClearstrikeTests::definition);
        AeGameTest.register(event, "clearstrike_primary_attack_targets_through_foliage", ClearstrikeTests::foliageHit);
        AeGameTest.register(event, "clearstrike_keeps_solid_blocks_opaque", ClearstrikeTests::solidObstructions);
        AeGameTest.register(event, "clearstrike_keeps_reach_and_weapon_gates", ClearstrikeTests::reachAndWeapon);
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        var access = helper.getLevel().registryAccess();
        check(helper, enchantment.value().getMaxLevel() == 1, "Clearstrike is not single-level");
        check(helper, !AeEnchantmentProfile.isAetherial(enchantment)
                && !AeEnchantmentProfile.isRune(enchantment)
                && !AeBacklash.canBacklash(access, enchantment, 1)
                && !AeBacklash.canBacklash(access, enchantment, 255),
            "Clearstrike lost Standard Book or no-backlash classification");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Clearstrike entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.MAINHAND)
                && !enchantment.value().matchingSlot(EquipmentSlot.OFFHAND)
                && !enchantment.value().matchingSlot(EquipmentSlot.HEAD),
            "Clearstrike did not restrict its active slot to mainhand");
        check(helper, new ItemStack(Items.DIAMOND_SWORD).supportsEnchantment(enchantment)
                && new ItemStack(Items.DIAMOND_AXE).supportsEnchantment(enchantment)
                && !new ItemStack(Items.DIAMOND_PICKAXE).supportsEnchantment(enchantment),
            "Clearstrike support is not sword and axe only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
                .is(Items.ENCHANTED_BOOK), "Clearstrike did not create an enchanted book");
        for (Block block : new Block[] {Blocks.SHORT_GRASS, Blocks.TALL_GRASS, Blocks.FERN,
                Blocks.LARGE_FERN, Blocks.DANDELION, Blocks.VINE, Blocks.DEAD_BUSH}) {
            check(helper, block.defaultBlockState().is(AeClearstrikeTargeting.FOLIAGE),
                "Clearstrike foliage tag omits " + block);
        }
        check(helper, !Blocks.OAK_LEAVES.defaultBlockState().is(AeClearstrikeTargeting.FOLIAGE)
                && !Blocks.STONE.defaultBlockState().is(AeClearstrikeTargeting.FOLIAGE),
            "Clearstrike tag includes solid leaves or stone");
        helper.succeed();
    }

    private static void foliageHit(GameTestHelper helper) {
        helper.setBlock(FOLIAGE, Blocks.SHORT_GRASS);
        check(helper, helper.getBlockState(FOLIAGE).is(Blocks.SHORT_GRASS), "test foliage did not stay placed");
        Player player = wielder(helper, Items.DIAMOND_SWORD, true);
        Zombie target = helper.spawn(EntityTypes.ZOMBIE, NEAR_TARGET);
        HitResult original = ordinary(player);
        check(helper, original.getType() == HitResult.Type.BLOCK, "plain ray did not stop on grass");
        HitResult selected = AeClearstrikeTargeting.pick(player, player, 1.0F, original);
        check(helper, selected instanceof EntityHitResult entity && entity.getEntity() == target,
            "Clearstrike did not select a living target through grass");
        float before = target.getHealth();
        player.attack(target);
        check(helper, target.getHealth() < before, "selected primary target did not take a real melee hit");
        helper.succeed();
    }

    private static void solidObstructions(GameTestHelper helper) {
        Player player = wielder(helper, Items.DIAMOND_SWORD, true);
        Zombie near = helper.spawn(EntityTypes.ZOMBIE, NEAR_TARGET);
        for (Block opaque : new Block[] {Blocks.STONE, Blocks.OAK_LEAVES}) {
            helper.setBlock(FOLIAGE, opaque);
            HitResult original = ordinary(player);
            check(helper, original.getType() == HitResult.Type.BLOCK,
                "plain ray did not stop on " + opaque);
            check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, original) == original,
                "Clearstrike passed through " + opaque);
        }

        near.discard();
        helper.setBlock(FOLIAGE, Blocks.SHORT_GRASS);
        helper.setBlock(NEAR_TARGET, Blocks.STONE);
        helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 5, 0));
        HitResult grass = ordinary(player);
        check(helper, grass.getType() == HitResult.Type.BLOCK, "plain ray did not stop on grass before wall");
        check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, grass) == grass,
            "Clearstrike passed through a solid wall behind grass");
        helper.succeed();
    }

    private static void reachAndWeapon(GameTestHelper helper) {
        helper.setBlock(FOLIAGE, Blocks.SHORT_GRASS);
        Player player = wielder(helper, Items.DIAMOND_AXE, true);
        Zombie near = helper.spawn(EntityTypes.ZOMBIE, NEAR_TARGET);
        HitResult original = ordinary(player);
        check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, original)
            instanceof EntityHitResult entity && entity.getEntity() == near,
            "enchanted axe did not select a nearby target");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_SWORD));
        check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, original) == original,
            "unenchanted sword received Clearstrike targeting");
        player.setItemInHand(InteractionHand.MAIN_HAND,
            EnchantmentHelper.createBook(new EnchantmentInstance(enchantment(helper), 1)));
        check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, original) == original,
            "held Clearstrike book changed melee targeting");

        near.discard();
        player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, Items.DIAMOND_SWORD));
        helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 7, 0));
        check(helper, AeClearstrikeTargeting.pick(player, player, 1.0F, original) == original,
            "Clearstrike selected a mob beyond native attack reach");
        helper.succeed();
    }

    private static Player wielder(GameTestHelper helper, Item item, boolean withEnchant) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setXRot(-90.0F);
        player.setYRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND,
            withEnchant ? enchanted(helper, item) : new ItemStack(item));
        check(helper, player.getViewVector(1.0F).y > 0.99,
            "test player is not looking straight up the same loaded chunk column");
        return player;
    }

    private static ItemStack enchanted(GameTestHelper helper, Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(enchantment(helper), 1);
        return stack;
    }

    private static HitResult ordinary(Player player) {
        return player.pick(player.getAttackRangeWith(player.getMainHandItem()).effectiveMaxRange(player), 1.0F, false);
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CLEARSTRIKE);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
