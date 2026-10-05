package aetherial.gametest;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeShepherd;
import aetherial.enchant.AeShepherdBleeding;
import aetherial.enchant.AeShepherdDice;

public final class ShepherdTests {
    private ShepherdTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "shepherd_real_shears_follow_level_radius_and_wear",
            ShepherdTests::radiusAndWear);
        AeGameTest.register(event, "shepherd_bonus_wool_matches_sheep_color",
            ShepherdTests::extraWool);
        AeGameTest.register(event, "shepherd_backlash_cancels_once_and_bleeds_four_health",
            ShepherdTests::backlash);
        AeGameTest.register(event, "shepherd_is_aetherial_altar_only_shears_book",
            ShepherdTests::definition);
    }

    private static void radiusAndWear(GameTestHelper helper) {
        DoubleSupplier previous = AeShepherdDice.heldRolls();
        AeShepherdDice.hold(AeShepherdDice.NEVER);
        try {
            Sheep primary = sheep(helper, 0);
            Sheep near = sheep(helper, 2);
            Sheep middle = sheep(helper, 4);
            Sheep far = sheep(helper, 6);
            Player player = player(helper);

            ItemStack levelTwo = shears(helper, 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, levelTwo);
            player.interactOn(primary, InteractionHand.MAIN_HAND, primary.position());
            check(helper, primary.isSheared() && near.isSheared() && !middle.isSheared() && !far.isSheared(),
                "Shepherd II did not shear exactly the sheep within three blocks");
            check(helper, levelTwo.getDamageValue() == 2,
                "Shepherd II did not spend one shear durability per sheep");

            primary.discard();
            near.discard();
            middle.discard();
            far.discard();
            Sheep primaryThree = sheep(helper, 0);
            Sheep withinFive = sheep(helper, 4);
            Sheep beyondFive = sheep(helper, 6);
            ItemStack levelThree = shears(helper, 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, levelThree);
            player.interactOn(primaryThree, InteractionHand.MAIN_HAND, primaryThree.position());
            check(helper, primaryThree.isSheared() && withinFive.isSheared() && !beyondFive.isSheared(),
                "Shepherd III did not use the five-block radius");
            check(helper, levelThree.getDamageValue() == 2,
                "Shepherd III did not spend one shear durability per sheep");

            primaryThree.discard();
            withinFive.discard();
            beyondFive.discard();
            Sheep limited = sheep(helper, 0);
            Sheep first = sheep(helper, 2);
            Sheep second = sheep(helper, 4);
            ItemStack nearlyBroken = shears(helper, 3);
            nearlyBroken.setDamageValue(nearlyBroken.getMaxDamage() - 2);
            player.setItemSlot(EquipmentSlot.MAINHAND, nearlyBroken);
            player.interactOn(limited, InteractionHand.MAIN_HAND, limited.position());
            check(helper, limited.isSheared() && first.isSheared() && !second.isSheared(),
                "Shepherd kept shearing after the shears broke");
        } finally {
            AeShepherdDice.hold(previous);
        }
        helper.succeed();
    }

    private static void extraWool(GameTestHelper helper) {
        DoubleSupplier previous = AeShepherdDice.heldRolls();
        try {
            Sheep blue = sheep(helper, 0);
            blue.setColor(DyeColor.BLUE);
            Player player = player(helper);
            ItemStack shears = shears(helper, 1);
            player.setItemSlot(EquipmentSlot.MAINHAND, shears);

            AeShepherdDice.hold(AeShepherdDice.NEVER);
            AeShepherd.afterPrimary(player, shears, blue, InteractionHand.MAIN_HAND, helper.getLevel(), 1);
            check(helper, woolAround(helper, blue, Blocks.WOOL.blue().asItem()) == 0,
                "Shepherd gave bonus wool when its roll was held to never");

            AeShepherdDice.hold(AeShepherdDice.ALWAYS);
            AeShepherd.afterPrimary(player, shears, blue, InteractionHand.MAIN_HAND, helper.getLevel(), 1);
            check(helper, woolAround(helper, blue, Blocks.WOOL.blue().asItem()) == 1,
                "Shepherd did not spawn exactly one extra blue wool");
        } finally {
            AeShepherdDice.hold(previous);
        }
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        DoubleSupplier previous = AeBacklashDice.heldRolls();
        try {
            Sheep primary = sheep(helper, 0);
            Sheep neighbor = sheep(helper, 2);
            Player player = player(helper);
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            ItemStack shears = shears(helper, 3);
            player.setItemSlot(EquipmentSlot.MAINHAND, shears);
            AtomicInteger rolls = new AtomicInteger();
            AeBacklashDice.hold(() -> { rolls.incrementAndGet(); return 0.0; });

            player.interactOn(primary, InteractionHand.MAIN_HAND, primary.position());
            check(helper, !primary.isSheared() && !neighbor.isSheared() && shears.getDamageValue() == 0,
                "Shepherd backlash sheared a sheep or wore the shears");
            check(helper, rolls.get() == 1, "Shepherd made more than one backlash roll for one action");

            var bleedSource = player.damageSources().source(AeShepherdBleeding.DAMAGE);
            check(helper, bleedSource.is(DamageTypeTags.BYPASSES_ARMOR)
                && bleedSource.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)
                && bleedSource.is(DamageTypeTags.BYPASSES_COOLDOWN)
                && bleedSource.is(DamageTypeTags.NO_KNOCKBACK),
                "Shepherd bleeding damage lost an armor, enchantment, cooldown, or knockback rule");

            float startHealth = player.getHealth();
            long startTime = helper.getLevel().getGameTime();
            player.setDeltaMovement(Vec3.ZERO);
            for (int pulse = 1; pulse <= 4; pulse++) {
                AeShepherdBleeding.tick(player, helper.getLevel(), startTime + pulse * 50L - 1);
                check(helper, Math.abs(player.getHealth() - (startHealth - pulse + 1.0F)) < 0.01F,
                    "Shepherd bleed arrived before its 2.5-second boundary");
                AeShepherdBleeding.tick(player, helper.getLevel(), startTime + pulse * 50L);
                check(helper, Math.abs(player.getHealth() - (startHealth - pulse)) < 0.01F,
                    "Shepherd bleed missed a 2.5-second pulse");
                check(helper, player.getDeltaMovement().equals(Vec3.ZERO),
                    "Shepherd bleed knocked the player back");
            }
            AeShepherdBleeding.tick(player, helper.getLevel(), startTime + 250L);
            check(helper, Math.abs(player.getHealth() - (startHealth - 4.0F)) < 0.01F,
                "Shepherd bleed did not stop after four health over ten seconds");
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        check(helper, enchantment.value().getMaxLevel() == 3,
            "Shepherd lost levels I–III");
        check(helper, AeEnchantmentProfile.isAetherial(enchantment)
            && !AeEnchantmentProfile.isRune(enchantment)
            && AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 1),
            "Shepherd lost its Aetherial Book base-backlash classification");
        check(helper, !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && !enchantment.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Shepherd entered an ordinary acquisition path");
        check(helper, enchantment.value().matchingSlot(EquipmentSlot.MAINHAND)
            && !enchantment.value().matchingSlot(EquipmentSlot.FEET),
            "Shepherd slot definition is not main hand");
        check(helper, new ItemStack(Items.SHEARS).supportsEnchantment(enchantment)
            && !new ItemStack(Items.IRON_PICKAXE).supportsEnchantment(enchantment),
            "Shepherd support is not shears only");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, 1))
            .is(Items.ENCHANTED_BOOK), "Shepherd did not produce a normal enchanted book");
        helper.succeed();
    }

    private static Sheep sheep(GameTestHelper helper, int x) {
        return helper.spawn(EntityTypes.SHEEP, new BlockPos(x, 2, 0));
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos position = helper.absolutePos(new BlockPos(0, 2, 1));
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
        return player;
    }

    private static ItemStack shears(GameTestHelper helper, int level) {
        ItemStack shears = new ItemStack(Items.SHEARS);
        shears.enchant(enchantment(helper), level);
        return shears;
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SHEPHERD);
    }

    private static int woolAround(GameTestHelper helper, Sheep sheep, net.minecraft.world.item.Item wool) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, sheep.getBoundingBox().inflate(3.0),
            entity -> entity.getItem().is(wool)).stream().mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
