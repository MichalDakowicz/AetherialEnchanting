package aetherial.gametest;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeMagnet;
import aetherial.essence.EssenceOrb;
import aetherial.registry.AeAttachments;
import aetherial.registry.AeEntities;

public final class MagnetTests {
    private MagnetTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "magnet_three_ranges_and_leggings_only", MagnetTests::ranges);
        AeGameTest.register(event, "magnet_moves_item_directly_to_wearer_on_higher_floor", MagnetTests::verticalRoute);
        AeGameTest.register(event, "magnet_toggle_survives_save_and_death_copy", MagnetTests::savedToggle);
        AeGameTest.register(event, "magnet_toggle_owner_and_pickup_delay", MagnetTests::permissions);
        AeGameTest.register(event, "magnet_direct_pull_obeys_wall_collision", MagnetTests::wallCollision);
        AeGameTest.register(event, "magnet_direct_pull_is_faster_for_all_orbs", MagnetTests::directSpeed);
        AeGameTest.register(event, "magnet_entity_tick_listener_selects_wearer", MagnetTests::eventListener);
    }

    private static void ranges(GameTestHelper helper) {
        Holder<Enchantment> magnet = magnet(helper);
        check(helper, magnet.value().getMaxLevel() == 3, "Magnet must have three levels");
        check(helper, new ItemStack(Items.IRON_LEGGINGS).supportsEnchantment(magnet),
            "leggings must support Magnet");
        check(helper, !new ItemStack(Items.IRON_BOOTS).supportsEnchantment(magnet),
            "boots must not support Magnet");
        check(helper, magnet.value().matchingSlot(EquipmentSlot.LEGS), "Magnet must apply in legs slot");
        check(helper, !magnet.value().matchingSlot(EquipmentSlot.MAINHAND)
                && !magnet.value().matchingSlot(EquipmentSlot.FEET),
            "Magnet must not apply outside the leggings slot");
        check(helper, !AeEnchantmentProfile.isAetherial(magnet)
                && !AeEnchantmentProfile.isRune(magnet)
                && !AeBacklash.canBacklash(helper.getLevel().registryAccess(), magnet, 1),
            "Magnet lost Standard Book or no-backlash classification");
        check(helper, !magnet.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && !magnet.is(EnchantmentTags.ON_RANDOM_LOOT),
            "Magnet entered an ordinary acquisition path");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(magnet, 1))
                .is(Items.ENCHANTED_BOOK), "Magnet did not create a standard enchanted book");

        ServerPlayer player = wearer(helper, new BlockPos(0, 2, 0));
        check(helper, player.getData(AeAttachments.MAGNET_ENABLED), "Magnet toggle must default on");
        ItemEntity item = new ItemEntity(helper.getLevel(), 0.0, player.getY(), 0.0,
            new ItemStack(Items.COBBLESTONE));
        for (int enchantLevel = 1; enchantLevel <= 3; enchantLevel++) {
            equip(player, magnet, enchantLevel);
            int range = AeMagnet.range(enchantLevel);
            check(helper, range == enchantLevel * 4 + 4, "wrong Magnet range at level " + enchantLevel);
            item.setPos(player.getX() + range - 0.2, player.getY(), player.getZ());
            item.setDeltaMovement(Vec3.ZERO);
            // The game-test template is tiny; explicitly load this boundary chunk so the test measures
            // range rather than the production route's unloaded-chunk guard.
            helper.getLevel().getChunkAt(item.blockPosition());
            check(helper, AeMagnet.attractTo(helper.getLevel(), item, player),
                "item inside level " + enchantLevel + " range was not attracted");
            check(helper, item.getDeltaMovement().x < 0.0,
                "item inside level " + enchantLevel + " range did not move toward wearer");
            item.setPos(player.getX() + range + 0.2, player.getY(), player.getZ());
            item.setDeltaMovement(Vec3.ZERO);
            check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player),
                "item outside level " + enchantLevel + " range was attracted");
        }
        player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
        item.setPos(player.getX() + 2.0, player.getY(), player.getZ());
        check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player),
            "unequipped Magnet kept pulling");
        ItemStack heldLeggings = new ItemStack(Items.IRON_LEGGINGS);
        heldLeggings.enchant(magnet, 3);
        player.setItemSlot(EquipmentSlot.MAINHAND, heldLeggings);
        check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player),
            "held Magnet leggings counted as worn");
        helper.succeed();
    }

    private static void permissions(GameTestHelper helper) {
        Holder<Enchantment> magnet = magnet(helper);
        ServerPlayer player = wearer(helper, new BlockPos(0, 2, 0));
        equip(player, magnet, 1);
        ItemEntity item = new ItemEntity(helper.getLevel(), player.getX() + 3.0, player.getY(),
            player.getZ(), new ItemStack(Items.DIAMOND));
        item.setPickUpDelay(20);
        check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player),
            "pickup delay was bypassed");
        item.setNoPickUpDelay();
        item.setTarget(UUID.randomUUID());
        check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player),
            "another player's owned item was attracted");
        item.setTarget(player.getUUID());
        check(helper, AeMagnet.attractTo(helper.getLevel(), item, player),
            "wearer's owned item was not attracted");
        player.setData(AeAttachments.MAGNET_ENABLED, false);
        item.setDeltaMovement(Vec3.ZERO);
        check(helper, !AeMagnet.attractTo(helper.getLevel(), item, player)
                && item.getDeltaMovement().equals(Vec3.ZERO), "toggle off did not stop attraction");
        AeMagnet.toggle(player);
        check(helper, player.getData(AeAttachments.MAGNET_ENABLED)
                && AeMagnet.attractTo(helper.getLevel(), item, player), "toggle did not restore attraction");
        helper.succeed();
    }

    private static void wallCollision(GameTestHelper helper) {
        Holder<Enchantment> magnet = magnet(helper);
        ServerPlayer player = wearer(helper, new BlockPos(4, 2, 0));
        equip(player, magnet, 1);
        for (int x = -2; x <= 6; x++) {
            for (int z = -4; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
            }
        }
        for (int z = -4; z <= 4; z++) {
            helper.setBlock(new BlockPos(2, 2, z), Blocks.STONE);
            helper.setBlock(new BlockPos(2, 3, z), Blocks.STONE);
        }
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 2, 0)));
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z,
            new ItemStack(Items.DIAMOND));
        ExperienceOrb xp = new ExperienceOrb(helper.getLevel(), start.x, start.y, start.z, 3);
        EssenceOrb essence = new EssenceOrb(AeEntities.ESSENCE_ORB.get(), helper.getLevel());
        essence.setPos(start.x, start.y, start.z);
        staysAtWall(helper, item, player, "item");
        staysAtWall(helper, xp, player, "experience orb");
        staysAtWall(helper, essence, player, "essence orb");
        helper.succeed();
    }

    private static void staysAtWall(GameTestHelper helper, Entity entity,
                                         ServerPlayer player, String label) {
        entity.setDeltaMovement(Vec3.ZERO);
        double wallX = helper.absolutePos(new BlockPos(2, 2, 0)).getX();
        for (int tick = 0; tick < 40; tick++) {
            check(helper, AeMagnet.attractTo(helper.getLevel(), entity, player),
                label + " attraction stopped against wall");
            entity.tick();
            check(helper, helper.getLevel().noBlockCollision(entity, entity.getBoundingBox(), false),
                label + " entered a solid block");
        }
        check(helper, entity.getX() < wallX && Math.abs(entity.getZ() - player.getZ()) < 0.1,
            label + " routed around or passed through wall instead of pulling directly");
    }

    private static void directSpeed(GameTestHelper helper) {
        ServerPlayer player = wearer(helper, new BlockPos(0, 2, 0));
        equip(player, magnet(helper), 1);
        Vec3 start = player.position().add(5.0, 0.0, 0.0);
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z,
            new ItemStack(Items.DIAMOND));
        ExperienceOrb xp = new ExperienceOrb(helper.getLevel(), start.x, start.y, start.z, 3);
        EssenceOrb essence = new EssenceOrb(AeEntities.ESSENCE_ORB.get(), helper.getLevel());
        essence.setPos(start);
        for (Entity entity : new Entity[]{item, xp, essence}) {
            entity.setDeltaMovement(0.0, 0.0, 0.3);
            for (int tick = 0; tick < 8; tick++) {
                check(helper, AeMagnet.attractTo(helper.getLevel(), entity, player),
                    "direct pull stopped before reaching the wearer");
                check(helper, Math.abs(entity.getDeltaMovement().z) < 0.0001,
                    "direct pull retained sideways momentum");
                entity.tick();
            }
            check(helper, entity.getX() < start.x - 1.7,
                "direct pull did not exceed the old gentle travel speed");
            check(helper, Math.abs(entity.getZ() - start.z) < 0.1,
                "direct pull strayed sideways without an obstacle");
        }
        helper.succeed();
    }

    private static void eventListener(GameTestHelper helper) {
        ServerPlayer player = wearer(helper, new BlockPos(0, 2, 0));
        equip(player, magnet(helper), 1);
        ItemEntity item = new ItemEntity(helper.getLevel(), player.getX() + 3.0,
            player.getY(), player.getZ(), new ItemStack(Items.COBBLESTONE));
        item.setDeltaMovement(Vec3.ZERO);
        // Mock players are not normally listed by ServerLevel. Temporarily expose just this player to the
        // production collector scan; remove it even when an assertion fails, so later tests see a clean list.
        helper.getLevel().players().add(player);
        try {
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(item));
            check(helper, item.getDeltaMovement().x < 0.0,
                "production entity-tick listener did not attract the item");
            item.setDeltaMovement(Vec3.ZERO);
            player.setData(AeAttachments.MAGNET_ENABLED, false);
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(item));
            check(helper, item.getDeltaMovement().equals(Vec3.ZERO),
                "production entity-tick listener ignored the saved off toggle");
        } finally {
            helper.getLevel().players().remove(player);
        }
        helper.succeed();
    }

    private static Holder<Enchantment> magnet(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.MAGNET);
    }

    private static void verticalRoute(GameTestHelper helper) {
        ServerPlayer player = wearer(helper, new BlockPos(0, 5, 0));
        equip(player, magnet(helper), 1);
        Vec3 start = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(0, 2, 0)));
        ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z,
            new ItemStack(Items.DIAMOND));
        item.setDeltaMovement(Vec3.ZERO);
        for (int tick = 0; tick < 80 && item.getY() < player.getY() - .5; tick++) {
            check(helper, AeMagnet.attractTo(helper.getLevel(), item, player), "vertical route stopped");
            item.tick();
            check(helper, helper.getLevel().noBlockCollision(item, item.getBoundingBox(), false),
                "vertical attraction entered a block");
        }
        check(helper, item.getY() > player.getY() - .5, "nearby item on lower floor did not reach wearer");
        helper.succeed();
    }

    private static void savedToggle(GameTestHelper helper) {
        ServerPlayer original = wearer(helper, new BlockPos(0, 2, 0));
        original.setData(AeAttachments.MAGNET_ENABLED, false);
        var output = net.minecraft.world.level.storage.TagValueOutput.createWithContext(
            net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
        original.saveWithoutId(output);
        ServerPlayer loaded = wearer(helper, new BlockPos(0, 2, 0));
        loaded.load(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
        check(helper, !loaded.getData(AeAttachments.MAGNET_ENABLED), "off toggle was lost during player reload");
        ServerPlayer respawned = wearer(helper, new BlockPos(0, 2, 0));
        net.neoforged.neoforge.attachment.AttachmentInternals.copyEntityAttachments(original, respawned, true);
        check(helper, !respawned.getData(AeAttachments.MAGNET_ENABLED), "off toggle was lost during death copy");
        helper.succeed();
    }

    private static ServerPlayer wearer(GameTestHelper helper, BlockPos pos) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        BlockPos absolute = helper.absolutePos(pos);
        player.setPos(absolute.getX() + 0.5, absolute.getY(), absolute.getZ() + 0.5);
        return player;
    }

    private static void equip(ServerPlayer player, Holder<Enchantment> magnet, int level) {
        ItemStack leggings = new ItemStack(Items.IRON_LEGGINGS);
        leggings.enchant(magnet, level);
        player.setItemSlot(EquipmentSlot.LEGS, leggings);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) {
            helper.fail(Component.literal(message));
        }
    }
}
