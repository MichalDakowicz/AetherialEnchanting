package aetherial.gametest;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.DoubleSupplier;

import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.*;
import aetherial.integrity.AeIntegrity;
import aetherial.network.ProspectorRevealPayload;

public final class ProspectorTests {
    private static final BlockPos MINED = new BlockPos(1, 2, 0);
    private static final BlockPos ORE = new BlockPos(3, 2, 0);
    private static final BlockPos FAR = new BlockPos(7, 2, 7);

    private ProspectorTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "prospector_real_stone_and_deepslate_mining", ProspectorTests::mining);
        AeGameTest.register(event, "prospector_backlash_keeps_real_ores_and_spends_real_tool", ProspectorTests::backlash);
        AeGameTest.register(event, "prospector_cooldown_expires_and_does_not_refresh", 240, ProspectorTests::cooldown);
        AeGameTest.register(event, "prospector_tool_substrate_and_proc_gates", ProspectorTests::gates);
        AeGameTest.register(event, "prospector_category_and_bounded_snapshot_codec", ProspectorTests::definitionAndCodec);
    }

    private static void mining(GameTestHelper helper) {
        DoubleSupplier previous = AeProspector.holdProcRollForTests(() -> 0.0);
        try {
            helper.setBlock(ORE, Blocks.DIAMOND_ORE);
            BlockPos gold = new BlockPos(4, 2, 0);
            helper.setBlock(gold, Blocks.DEEPSLATE_GOLD_ORE);
            helper.setBlock(FAR, Blocks.DEEPSLATE_GOLD_ORE);
            for (var substrate : List.of(Blocks.STONE, Blocks.DEEPSLATE)) {
                ServerPlayer player = miner(helper, Items.IRON_PICKAXE, 1);
                helper.setBlock(MINED, substrate);
                check(helper, player.gameMode.destroyBlock(helper.absolutePos(MINED)), "real mining failed");
                var reveal = AeProspector.lastReveal(player);
                check(helper, reveal != null && reveal.positions().contains(helper.absolutePos(ORE)),
                    "successful mining did not reveal actual tagged ore");
                check(helper, reveal.outlines().stream().anyMatch(outline -> outline.position().equals(helper.absolutePos(ORE))
                    && outline.color() == ProspectorRules.oreColor("diamond_ore")), "diamond outline lost its hue");
                check(helper, reveal.outlines().stream().anyMatch(outline -> outline.position().equals(helper.absolutePos(gold))
                    && outline.color() == ProspectorRules.oreColor("gold_ore")), "gold outline lost its hue");
                check(helper, !reveal.positions().contains(helper.absolutePos(FAR)), "ore beyond eight blocks was revealed");
                check(helper, reveal.until() == helper.getLevel().getGameTime() + 60
                    && reveal.dimension().equals(helper.getLevel().dimension().identifier()), "wrong reveal time or dimension");
                check(helper, helper.getBlockState(MINED).isAir() && player.getMainHandItem().getDamageValue() == 1,
                    "reveal altered normal block removal or mining wear");
                var expectedDrop = substrate == Blocks.STONE ? Items.COBBLESTONE : Items.COBBLED_DEEPSLATE;
                check(helper, helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new AABB(helper.absolutePos(MINED)).inflate(1)).stream().anyMatch(item -> item.getItem().is(expectedDrop)),
                    "reveal suppressed ordinary mining loot");
            }
        } finally { AeProspector.holdProcRollForTests(previous); }
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        DoubleSupplier proc = AeProspector.holdProcRollForTests(() -> 0.0);
        DoubleSupplier dice = AeBacklashDice.heldRolls();
        try {
            helper.setBlock(ORE, Blocks.IRON_ORE);
            helper.setBlock(new BlockPos(2, 2, 0), Blocks.COBBLESTONE);
            helper.setBlock(MINED, Blocks.STONE);
            ServerPlayer player = miner(helper, Items.IRON_PICKAXE, 3);
            ItemStack tool = player.getMainHandItem();
            AeIntegrity.ensurePool(tool, 100);
            AtomicInteger rolls = new AtomicInteger();
            AeBacklashDice.hold(() -> { rolls.incrementAndGet(); return 0.0; });
            check(helper, player.gameMode.destroyBlock(helper.absolutePos(MINED)), "Prospector backlash cancelled mining");
            var reveal = AeProspector.lastReveal(player);
            check(helper, reveal != null && reveal.positions().contains(helper.absolutePos(ORE)),
                "backlash hid real ores");
            var falseOutlines = reveal.positions().stream()
                .filter(pos -> !helper.getLevel().getBlockState(pos).is(Tags.Blocks.ORES)).toList();
            check(helper, falseOutlines.size() == 1 && !helper.getLevel().getBlockState(falseOutlines.getFirst())
                .getCollisionShape(helper.getLevel(), falseOutlines.getFirst()).isEmpty(), "backlash did not add exactly one solid fake");
            check(helper, reveal.outlines().stream().anyMatch(outline -> outline.position().equals(falseOutlines.getFirst())
                && outline.color() == ProspectorRules.oreColor("iron_ore")),
                "false outline should borrow a plausible nearby ore color");
            check(helper, rolls.get() == 1 && AeIntegrity.on(tool).orElseThrow().current() == 99,
                "reveal did not make one roll and spend one point on surviving real pickaxe");
            check(helper, helper.getBlockState(ORE).is(Blocks.IRON_ORE), "outlining mutated ore block");
        } finally { AeBacklashDice.hold(dice); AeProspector.holdProcRollForTests(proc); }
        helper.succeed();
    }

    private static void cooldown(GameTestHelper helper) {
        ServerPlayer player = miner(helper, Items.IRON_PICKAXE, 2);
        mineHeld(helper, player);
        var first = AeProspector.lastReveal(player);
        check(helper, first != null, "initial reveal failed");
        mineHeld(helper, player);
        check(helper, AeProspector.lastReveal(player) == first, "cooldown mining refreshed or replaced reveal");
        helper.runAfterDelay(199, () -> {
            mineHeld(helper, player);
            check(helper, AeProspector.lastReveal(player) == first,
                "Prospector activated one tick before its ten-second cooldown ended");
        });
        helper.runAfterDelay(200, () -> {
            mineHeld(helper, player);
            var second = AeProspector.lastReveal(player);
            check(helper, second != null && second != first && second.until() >= first.until() + 200,
                "ten-second activation cooldown never ended");
            helper.succeed();
        });
    }

    private static void mineHeld(GameTestHelper helper, ServerPlayer player) {
        DoubleSupplier previous = AeProspector.holdProcRollForTests(() -> 0.0);
        try {
            helper.setBlock(MINED, Blocks.STONE);
            player.gameMode.destroyBlock(helper.absolutePos(MINED));
        } finally { AeProspector.holdProcRollForTests(previous); }
    }

    private static void gates(GameTestHelper helper) {
        DoubleSupplier previous = AeProspector.holdProcRollForTests(() -> 0.0);
        try {
            ServerPlayer wrongTool = miner(helper, Items.IRON_SHOVEL, 3);
            helper.setBlock(MINED, Blocks.STONE);
            wrongTool.gameMode.destroyBlock(helper.absolutePos(MINED));
            check(helper, AeProspector.lastReveal(wrongTool) == null, "non-pickaxe activated reveal");
            ServerPlayer wrongBlock = miner(helper, Items.IRON_PICKAXE, 3);
            helper.setBlock(MINED, Blocks.COBBLESTONE);
            wrongBlock.gameMode.destroyBlock(helper.absolutePos(MINED));
            check(helper, AeProspector.lastReveal(wrongBlock) == null, "non-stone substrate activated reveal");
            AeProspector.holdProcRollForTests(() -> 1.0);
            mineWithCurrentRoll(helper, wrongBlock);
            check(helper, AeProspector.lastReveal(wrongBlock) == null, "failed chance activated reveal");
        } finally { AeProspector.holdProcRollForTests(previous); }
        helper.succeed();
    }

    private static void mineWithCurrentRoll(GameTestHelper helper, ServerPlayer player) {
        helper.setBlock(MINED, Blocks.STONE);
        player.gameMode.destroyBlock(helper.absolutePos(MINED));
    }

    private static void definitionAndCodec(GameTestHelper helper) {
        Holder<Enchantment> power = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PROSPECTOR);
        check(helper, power.value().getMaxLevel() == 3 && new ItemStack(Items.IRON_PICKAXE).supportsEnchantment(power)
            && !new ItemStack(Items.IRON_AXE).supportsEnchantment(power), "wrong Prospector levels or tool");
        check(helper, AeEnchantmentProfile.isAetherial(power) && !AeEnchantmentProfile.isRune(power)
            && AeBacklash.canBacklash(helper.getLevel().registryAccess(), power, 1)
            && !power.is(EnchantmentTags.IN_ENCHANTING_TABLE) && !power.is(EnchantmentTags.ON_RANDOM_LOOT),
            "wrong Aetherial Book, base backlash or altar-only classification");
        var source = new ProspectorRevealPayload(helper.getLevel().dimension().identifier(),
            List.of(new ProspectorRevealPayload.Outline(helper.absolutePos(ORE), 0xFF5DD9D2)), 60);
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            ProspectorRevealPayload.CODEC.encode(buffer, source);
            check(helper, source.equals(ProspectorRevealPayload.CODEC.decode(buffer)) && buffer.readableBytes() == 0,
                "reveal snapshot lost wire data");
            buffer.clear();
            net.minecraft.resources.Identifier.STREAM_CODEC.encode(buffer, source.dimension());
            buffer.writeLong(60);
            buffer.writeVarInt(4097);
            boolean rejected = false;
            try { ProspectorRevealPayload.CODEC.decode(buffer); } catch (IllegalArgumentException expected) { rejected = true; }
            check(helper, rejected, "oversized reveal snapshot accepted");
        } finally { buffer.release(); }
        helper.succeed();
    }

    private static ServerPlayer miner(GameTestHelper helper, net.minecraft.world.item.Item item, int rank) {
        ServerPlayer player = (ServerPlayer)helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos center = helper.absolutePos(new BlockPos(0, 2, 0));
        player.setPos(center.getX() + .5, center.getY(), center.getZ() + .5);
        ItemStack tool = new ItemStack(item);
        tool.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PROSPECTOR), rank);
        player.setItemSlot(EquipmentSlot.MAINHAND, tool);
        return player;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
