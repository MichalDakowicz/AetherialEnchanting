package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class MountedFrostWalkerTests {
    private static final BlockPos ORIGIN = new BlockPos(2, 1, 2);

    private MountedFrostWalkerTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "mounted_frost_walker_freezes_for_horse_donkey_and_mule", MountedFrostWalkerTests::mounts);
        AeGameTest.register(event, "mounted_frost_walker_requires_boots_and_ground", MountedFrostWalkerTests::guards);
    }

    private static AbstractHorse mount(GameTestHelper helper, EntityType<? extends AbstractHorse> type, int level) {
        for (int x = -1; x <= 5; x++) {
            for (int z = -1; z <= 5; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.WATER);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.AIR);
            }
        }
        AbstractHorse horse = helper.spawn(type, ORIGIN);
        horse.setTamed(true);
        horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack(Items.SADDLE));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack boots = new ItemStack(Items.DIAMOND_BOOTS);
        if (level > 0) {
            boots.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.FROST_WALKER), level);
        }
        player.setItemSlot(EquipmentSlot.FEET, boots);
        player.startRiding(horse);
        horse.setOnGround(true);
        return horse;
    }

    private static void mounts(GameTestHelper helper) {
        for (var type : java.util.List.of(EntityTypes.HORSE, EntityTypes.DONKEY, EntityTypes.MULE)) {
            AbstractHorse horse = mount(helper, type, 1);
            horse.baseTick();
            if (!helper.getBlockState(ORIGIN.offset(2, -1, 0)).is(Blocks.FROSTED_ICE)) {
                helper.fail("Rider Frost Walker failed for " + type);
            }
            if (!helper.getBlockState(ORIGIN.offset(3, -1, 3)).is(Blocks.WATER)) {
                helper.fail("Mounted Frost Walker exceeded vanilla level-I disk");
            }
            horse.ejectPassengers();
            horse.discard();
        }
        helper.succeed();
    }

    private static void guards(GameTestHelper helper) {
        AbstractHorse plain = mount(helper, EntityTypes.HORSE, 0);
        plain.baseTick();
        if (!helper.getBlockState(ORIGIN.offset(2, -1, 0)).is(Blocks.WATER)) {
            helper.fail("Unenchanted rider froze water");
        }
        plain.ejectPassengers();
        plain.discard();
        AbstractHorse airborne = mount(helper, EntityTypes.HORSE, 1);
        airborne.setOnGround(false);
        airborne.baseTick();
        if (!helper.getBlockState(ORIGIN.offset(2, -1, 0)).is(Blocks.WATER)) {
            helper.fail("Airborne mount froze water");
        }
        helper.succeed();
    }
}
