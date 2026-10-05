package aetherial.gametest;

import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.BacklashAction;
import aetherial.enchant.BacklashChance;
import aetherial.enchant.BacklashEffects;
import aetherial.integrity.AeIntegrity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

public final class EfficiencyFeedbackTests {
    private EfficiencyFeedbackTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "efficiency_quarter_chance_matches_actual_roll", EfficiencyFeedbackTests::chance);
        AeGameTest.register(event, "efficiency_real_break_fatigue_ends_after_half_second", EfficiencyFeedbackTests::fatigue);
    }

    private static ItemStack pick(GameTestHelper helper) {
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.EFFICIENCY), 6);
        AeIntegrity.ensurePool(tool, 40);
        return tool;
    }

    private static void chance(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        ItemStack tool = pick(helper);
        double expected = BacklashChance.chance(1, false, 0, false) * 0.25;
        if (Math.abs(AeBacklashRoll.chanceFor(access, tool, BacklashAction.BLOCK_BREAK) - expected) > 1e-10)
            helper.fail("Efficiency preview did not quarter backlash chance");
        if (AeBacklashRoll.roll(access, tool, BacklashAction.BLOCK_BREAK, () -> expected + 0.001).fizzles())
            helper.fail("Efficiency actual roll ignored reduced chance");
        if (!AeBacklashRoll.roll(access, tool, BacklashAction.BLOCK_BREAK, () -> expected - 0.001).fizzles())
            helper.fail("Efficiency actual roll missed chance boundary");
        helper.succeed();
    }

    private static void fatigue(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack tool = pick(helper);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 1, 2));
        helper.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        var event = new BreakBlockEvent(helper.getLevel(), pos, Blocks.STONE.defaultBlockState(), player);
        var oldDice = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try { NeoForge.EVENT_BUS.post(event); }
        finally { AeBacklashDice.hold(oldDice); }
        var fatigue = player.getEffect(MobEffects.MINING_FATIGUE);
        if (!event.isCanceled() || fatigue == null || fatigue.getDuration() != 10
                || tool.getDamageValue() != BacklashEffects.SLIP_TOOL_DAMAGE)
            helper.fail("Efficiency real slip did not apply half-second cost");
        for (int tick = 0; tick < 11; tick++) player.tick();
        if (player.hasEffect(MobEffects.MINING_FATIGUE)) helper.fail("Efficiency fatigue outlasted half a second");
        helper.succeed();
    }
}
