package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import aetherial.enchant.AeEnchantments;
import aetherial.registry.AeAttachments;

public final class DuskTests {
    private DuskTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "dusk_day_night_cadence_equipment_and_fragility", DuskTests::cycle);
        AeGameTest.register(event, "dusk_night_break_triggers_volatility", DuskTests::breaks);
        AeGameTest.register(event, "dusk_offhand_and_fixed_dimensions", DuskTests::dimensions);
        AeGameTest.register(event, "dusk_equipping_independent_timers_and_reset", DuskTests::equipping);
    }

    private static ItemStack cursed(GameTestHelper helper, Item item, int damage) {
        ItemStack stack = new ItemStack(item);
        stack.setDamageValue(damage);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.DUSK), 1);
        return stack;
    }

    private static void cycle(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        var data = (ServerLevelData) level.getLevelData();
        long previousGame = level.getGameTime();
        long previousClock = level.getDefaultClockTime();
        try {
            var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            check(helper, !Enchantment.areCompatible(registry.getOrThrow(AeEnchantments.FRAGILITY),
                registry.getOrThrow(AeEnchantments.DUSK)), "Dusk must reject Fragility");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack hand = cursed(helper, Items.DIAMOND_PICKAXE, 10);
            ItemStack armor = cursed(helper, Items.DIAMOND_CHESTPLATE, 10);
            ItemStack spare = cursed(helper, Items.DIAMOND_SWORD, 10);
            player.setItemInHand(InteractionHand.MAIN_HAND, hand);
            player.setItemSlot(EquipmentSlot.CHEST, armor);
            player.getInventory().setItem(9, spare);
            level.getServer().clockManager().setTotalTicks(clock, 6000);
            data.setGameTime(399);
            tick(player, 19);
            check(helper, hand.getDamageValue() == 10 && armor.getDamageValue() == 10, "Dusk ticked early");
            data.setGameTime(400);
            tick(player);
            check(helper, hand.getDamageValue() == 9 && armor.getDamageValue() == 9 && spare.getDamageValue() == 10,
                "Day repair scope or amount wrong");
            tick(player, 20);
            check(helper, hand.getDamageValue() == 8 && armor.getDamageValue() == 8 && spare.getDamageValue() == 10,
                "Dusk did not repeat after one second");
            hand.enchant(registry.getOrThrow(Enchantments.UNBREAKING), 3);
            level.getServer().clockManager().setTotalTicks(clock, 18000);
            data.setGameTime(800);
            tick(player, 20);
            check(helper, hand.getDamageValue() == 9 && armor.getDamageValue() == 9 && spare.getDamageValue() == 10,
                "Night wear scope or exact amount wrong");
            hand.enchant(registry.getOrThrow(AeEnchantments.FRAGILITY), 1);
            armor.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            level.getServer().clockManager().setTotalTicks(clock, 6000);
            data.setGameTime(1200);
            tick(player, 20);
            check(helper, hand.getDamageValue() == 9 && armor.getDamageValue() == 9,
                "Fragility or unbreakable gear repaired");
        } finally {
            data.setGameTime(previousGame);
            level.getServer().clockManager().setTotalTicks(clock, previousClock);
        }
        helper.succeed();
    }

    private static void breaks(GameTestHelper helper) {
        var level = helper.getLevel();
        var data = (ServerLevelData) level.getLevelData();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long previousGame = level.getGameTime();
        long previousClock = level.getDefaultClockTime();
        try {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 0.5)));
            ItemStack stack = cursed(helper, Items.DIAMOND_SWORD, new ItemStack(Items.DIAMOND_SWORD).getMaxDamage() - 1);
            stack.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(AeEnchantments.VOLATILITY), 1);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            var neighbour = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 0));
            float health = neighbour.getHealth();
            level.getServer().clockManager().setTotalTicks(clock, 18000);
            data.setGameTime(400);
            tick(player, 19);
            check(helper, !stack.isEmpty() && neighbour.getHealth() == health, "Night break happened before one second");
            tick(player);
            check(helper, stack.isEmpty() && neighbour.getHealth() < health, "Night break failed to trigger Volatility");
        } finally {
            data.setGameTime(previousGame);
            level.getServer().clockManager().setTotalTicks(clock, previousClock);
        }
        helper.succeed();
    }

    private static void tick(Player player) {
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
    }

    private static void tick(Player player, int ticks) {
        for (int i = 0; i < ticks; i++) tick(player);
    }

    private static void equipping(GameTestHelper helper) {
        var level = helper.getLevel();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long previousClock = level.getDefaultClockTime();
        try {
            level.getServer().clockManager().setTotalTicks(clock, 6000);
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack first = cursed(helper, Items.DIAMOND_PICKAXE, 10);
            ItemStack second = cursed(helper, Items.SHIELD, 10);
            player.setItemInHand(InteractionHand.MAIN_HAND, first);
            tick(player, 10);
            player.setItemInHand(InteractionHand.OFF_HAND, second);
            tick(player, 9);
            check(helper, first.getDamageValue() == 10 && second.getDamageValue() == 10, "New equipment ticked early");
            tick(player);
            check(helper, first.getDamageValue() == 9 && second.getDamageValue() == 10,
                "New equipment inherited another item's partial second");
            tick(player, 10);
            check(helper, first.getDamageValue() == 9 && second.getDamageValue() == 9, "Independent timer missed repair");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            tick(player);
            check(helper, !player.hasData(AeAttachments.DUSK_TIMING), "Unequipped timer remained attached");
            player.setItemInHand(InteractionHand.MAIN_HAND, first);
            tick(player, 19);
            check(helper, first.getDamageValue() == 9, "Re-equipping inherited an old countdown");
            tick(player);
            check(helper, first.getDamageValue() == 8, "Re-equipped item did not start after one second");
        } finally {
            level.getServer().clockManager().setTotalTicks(clock, previousClock);
        }
        helper.succeed();
    }

    private static void dimensions(GameTestHelper helper) {
        var level = helper.getLevel();
        var data = (ServerLevelData) level.getLevelData();
        var clock = level.dimensionType().defaultClock().orElseThrow();
        long previousGame = level.getGameTime();
        long previousClock = level.getDefaultClockTime();
        try {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack stack = cursed(helper, Items.SHIELD, 10);
            player.setItemInHand(InteractionHand.OFF_HAND, stack);
            data.setGameTime(400);
            level.getServer().clockManager().setTotalTicks(clock, 18000);
            tick(player, 20);
            check(helper, stack.getDamageValue() == 11, "Offhand shield missed night wear");
            stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
            tick(player, 40);
            check(helper, stack.getDamageValue() == 11, "Unbreakable shield took night wear");
            stack.remove(DataComponents.UNBREAKABLE);
            var setLevel = net.minecraft.world.entity.Entity.class.getDeclaredMethod("setLevel",
                net.minecraft.world.level.Level.class);
            setLevel.setAccessible(true);
            for (var dimension : java.util.List.of(net.minecraft.world.level.Level.NETHER, net.minecraft.world.level.Level.END)) {
                var other = level.getServer().getLevel(dimension);
                check(helper, other != null, "Test dimension absent");
                setLevel.invoke(player, other);
                tick(player, 40);
                check(helper, stack.getDamageValue() == 11, "Dusk ticked in fixed-time dimension " + dimension);
                check(helper, !player.hasData(AeAttachments.DUSK_TIMING), "Fixed-time dimension kept countdown");
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        } finally {
            data.setGameTime(previousGame);
            level.getServer().clockManager().setTotalTicks(clock, previousClock);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
