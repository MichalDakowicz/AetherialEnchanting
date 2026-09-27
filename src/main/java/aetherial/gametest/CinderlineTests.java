package aetherial.gametest;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFishingHook;

public final class CinderlineTests {
    private static final Set<Item> LAVA_LOOT = Set.of(Items.QUARTZ, Items.GOLD_NUGGET, Items.NETHER_WART,
        Items.MAGMA_CREAM, Items.OBSIDIAN, Items.BLAZE_ROD, Items.ANCIENT_DEBRIS);

    private CinderlineTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "cinderline_lava_bite_and_loot", CinderlineTests::lavaCatch);
        AeGameTest.register(event, "cinderline_leaves_plain_lava_and_water_rules", CinderlineTests::unchangedRules);
    }

    private static void lavaCatch(GameTestHelper helper) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.CINDERLINE);
        if (enchantment.value().getMaxLevel() != 1
            || !new ItemStack(Items.FISHING_ROD).supportsEnchantment(enchantment)
            || !enchantment.value().matchingSlot(EquipmentSlot.MAINHAND)) {
            helper.fail(Component.literal("Cinderline definition is not single-level fishing rod enchantment"));
        }

        helper.setBlock(new BlockPos(0, 0, 0), Blocks.LAVA);
        Player player = player(helper);
        ItemStack rod = new ItemStack(Items.FISHING_ROD);
        rod.enchant(enchantment, 1);
        FishingHook hook = cast(helper, player, rod);
        setAtFluid(helper, hook);
        if (!((AeFishingHook) hook).aetherial$hasCinderline() || !hook.fireImmune()) {
            helper.fail(Component.literal("Cast Cinderline hook did not become fire immune"));
        }

        setNibble(helper, hook, 3);
        hook.tick();
        hook.tick();
        if (nibble(helper, hook) != 2 || hook.isRemoved()) {
            helper.fail(Component.literal("Cinderline hook did not progress bite timer in lava"));
        }
        hook.retrieve(rod);
        List<ItemEntity> drops = drops(helper, hook);
        if (drops.size() != 1 || !LAVA_LOOT.contains(drops.getFirst().getItem().getItem())) {
            helper.fail(Component.literal("Lava catch did not use Cinderline loot table"));
        }
        ItemEntity drop = drops.getFirst();
        BlockPos lava = helper.absolutePos(new BlockPos(0, 0, 0));
        double surface = lava.getY() + helper.getLevel().getFluidState(lava).getHeight(helper.getLevel(), lava);
        if (drop.getY() < surface + 0.19) {
            helper.fail(Component.literal("Cinderline catch spawned inside lava"));
        }
        for (int i = 0; i < 5; i++) {
            drop.tick();
            if (drop.isRemoved() || drop.isOnFire()) {
                helper.fail(Component.literal("Cinderline catch burned during pull"));
            }
        }
        helper.succeed();
    }

    private static void unchangedRules(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.LAVA);
        Player player = player(helper);
        ItemStack plain = new ItemStack(Items.FISHING_ROD);
        FishingHook hook = cast(helper, player, plain);
        setAtFluid(helper, hook);
        setNibble(helper, hook, 3);
        hook.tick();
        hook.tick();
        if (((AeFishingHook) hook).aetherial$hasCinderline() || hook.fireImmune()
            || nibble(helper, hook) != 3) {
            helper.fail(Component.literal("Plain bobber gained lava fishing behavior"));
        }
        hook.discard();

        helper.setBlock(new BlockPos(0, 0, 0), Blocks.WATER);
        ItemStack cinderline = new ItemStack(Items.FISHING_ROD);
        cinderline.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.CINDERLINE), 1);
        FishingHook waterHook = cast(helper, player, cinderline);
        setAtFluid(helper, waterHook);
        setNibble(helper, waterHook, 3);
        waterHook.tick();
        waterHook.tick();
        if (nibble(helper, waterHook) != 2) {
            helper.fail(Component.literal("Cinderline changed water bite timing"));
        }
        waterHook.retrieve(cinderline);
        List<ItemEntity> drops = drops(helper, waterHook);
        if (drops.isEmpty() || drops.stream().anyMatch(drop -> LAVA_LOOT.contains(drop.getItem().getItem()))) {
            helper.fail(Component.literal("Cinderline changed water loot"));
        }
        helper.succeed();
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos pos = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return player;
    }

    private static FishingHook cast(GameTestHelper helper, Player player, ItemStack rod) {
        player.setItemInHand(InteractionHand.MAIN_HAND, rod);
        ((FishingRodItem) rod.getItem()).use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        if (player.fishing == null) {
            helper.fail(Component.literal("Rod did not spawn a fishing hook"));
        }
        return player.fishing;
    }

    private static void setAtFluid(GameTestHelper helper, FishingHook hook) {
        BlockPos pos = helper.absolutePos(new BlockPos(0, 0, 0));
        hook.setPos(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5);
    }

    private static List<ItemEntity> drops(GameTestHelper helper, FishingHook hook) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(hook.blockPosition()).inflate(2.0));
    }

    private static void setNibble(GameTestHelper helper, FishingHook hook, int value) {
        try {
            Field field = FishingHook.class.getDeclaredField("nibble");
            field.setAccessible(true);
            field.setInt(hook, value);
        } catch (ReflectiveOperationException error) {
            helper.fail(Component.literal("Could not set fishing bite: " + error));
        }
    }

    private static int nibble(GameTestHelper helper, FishingHook hook) {
        try {
            Field field = FishingHook.class.getDeclaredField("nibble");
            field.setAccessible(true);
            return field.getInt(hook);
        } catch (ReflectiveOperationException error) {
            helper.fail(Component.literal("Could not read fishing bite: " + error));
            return -1;
        }
    }
}
