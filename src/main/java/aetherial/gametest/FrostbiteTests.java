package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import aetherial.AeConfig;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFrostbite;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/** Real damage and movement checks for the Frostbite combat window. */
public final class FrostbiteTests {
    private FrostbiteTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "frostbite_definition_and_fire_exclusion", FrostbiteTests::definition);
        AeGameTest.register(event, "frostbite_tiers_and_freeze_expire", FrostbiteTests::tiersAndExpiry);
        AeGameTest.register(event, "frostbite_non_zombie_mobs_share_tint_clock_and_expiry", FrostbiteTests::allMobVisuals);
        AeGameTest.register(event, "frostbite_shatter_shards_and_allies", FrostbiteTests::shatterAndAllies);
        AeGameTest.register(event, "frostbite_shatter_kills_durable_armored_target_only_while_frozen",
            FrostbiteTests::lethalShatter);
        AeGameTest.register(event, "frostbite_boss_only_slows", FrostbiteTests::bossOnlySlows);
        AeGameTest.register(event, "frostbite_nested_damage_cannot_reproc", FrostbiteTests::nestedDamage);
    }

    private static void definition(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var registry = access.lookupOrThrow(Registries.ENCHANTMENT);
        var frostbite = registry.getOrThrow(AeEnchantments.FROSTBITE);
        check(helper, frostbite.value().getMaxLevel() == 3 && AeEnchantmentProfile.isAetherial(frostbite)
            && !AeEnchantmentProfile.isRune(frostbite), "Frostbite category or tiers changed");
        check(helper, !frostbite.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && !frostbite.is(EnchantmentTags.ON_RANDOM_LOOT), "Frostbite lost altar-only acquisition");
        for (int tier = 1; tier <= 3; tier++) {
            check(helper, !AeBacklash.canBacklash(access, frostbite, tier), "Frostbite unexpectedly backlashes");
        }
        check(helper, frostbite.value().isSupportedItem(new ItemStack(Items.DIAMOND_SWORD))
            && frostbite.value().isSupportedItem(new ItemStack(Items.DIAMOND_AXE))
            && !frostbite.value().isSupportedItem(new ItemStack(Items.DIAMOND_PICKAXE)), "Frostbite tool support changed");
        check(helper, !Enchantment.areCompatible(frostbite, registry.getOrThrow(Enchantments.FIRE_ASPECT))
            && !Enchantment.areCompatible(frostbite, registry.getOrThrow(Enchantments.FLAME))
            && !Enchantment.areCompatible(frostbite, registry.getOrThrow(AeEnchantments.LIGHTNING_STRIKE)),
            "Fire enchantments combined with Frostbite");
        check(helper, Enchantment.areCompatible(frostbite, registry.getOrThrow(AeEnchantments.ECHO)),
            "Frostbite rejected non-fire powers");
        helper.succeed();
    }

    private static void tiersAndExpiry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long originalTime = level.getGameTime();
        double oldRoll = AeFrostbite.forceFreezeRollForTests(1.0);
        try {
            for (int tier = 1; tier <= 3; tier++) {
                Player player = wielder(helper, tier, false);
                Zombie target = unarmoredZombie(helper, new BlockPos(tier - 1, 1, 0));
                double ordinary = target.getAttributeValue(Attributes.MOVEMENT_SPEED);
                hit(level, target, player, 1.0F);
                var visual = target.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL);
                check(helper, visual.coverage(originalTime) == 0.0F
                    && visual.coverage(originalTime + 10) > 0.0F
                    && visual.coverage(originalTime + 25) > visual.coverage(originalTime + 10),
                    "Zombie ice clock did not grow during slow");
                double expectedSlow = switch (tier) {
                    case 1 -> AeConfig.FROSTBITE_SLOW_I.get();
                    case 2 -> AeConfig.FROSTBITE_SLOW_II.get();
                    default -> AeConfig.FROSTBITE_SLOW_III.get();
                };
                near(helper, target.getAttributeValue(Attributes.MOVEMENT_SPEED), ordinary * (1.0 - expectedSlow),
                    "tier " + tier + " movement slow");
            }

            AeFrostbite.forceFreezeRollForTests(0.0);
            Player player = wielder(helper, 3, false);
            Zombie frozen = unarmoredZombie(helper, new BlockPos(0, 1, 2));
            double ordinary = frozen.getAttributeValue(Attributes.MOVEMENT_SPEED);
            hit(level, frozen, player, 1.0F);
            check(helper, AeFrostbite.isFrozen(frozen), "forced level III roll did not freeze");
            check(helper, frozen.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)
                .coverage(originalTime) == 1.0F, "Frozen zombie was not fully icy");
            near(helper, frozen.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "frozen movement");
            frozen.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, 100, 2));
            frozen.setDeltaMovement(0.0, 0.0, 0.0);
            frozen.jumpFromGround();
            near(helper, frozen.getDeltaMovement().y, 0.0, "frozen jump boost");

            data.setGameTime(originalTime + AeConfig.FROSTBITE_FREEZE_TICKS.get());
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(frozen));
            check(helper, !AeFrostbite.isFrozen(frozen), "freeze lasted past its window");
            near(helper, frozen.getAttributeValue(Attributes.MOVEMENT_SPEED),
                ordinary * (1.0 - AeConfig.FROSTBITE_SLOW_III.get()), "remaining slow after thaw");

            data.setGameTime(originalTime + AeConfig.FROSTBITE_SLOW_TICKS.get());
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(frozen));
            near(helper, frozen.getAttributeValue(Attributes.MOVEMENT_SPEED), ordinary, "slow expiry");
            check(helper, frozen.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)
                .equals(aetherial.enchant.FrostbiteVisual.EMPTY), "Expired zombie kept ice snapshot");
        } finally {
            data.setGameTime(originalTime);
            AeFrostbite.forceFreezeRollForTests(oldRoll);
        }
        helper.succeed();
    }

    private static void shatterAndAllies(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double oldRoll = AeFrostbite.forceFreezeRollForTests(0.0);
        try {
            Player player = wielder(helper, 3, false);
            Zombie target = unarmoredZombie(helper, new BlockPos(0, 1, 0));
            Zombie nearEnemy = unarmoredZombie(helper, new BlockPos(2, 1, 0));
            Zombie farEnemy = unarmoredZombie(helper, new BlockPos(4, 1, 0));
            Wolf ally = helper.spawn(EntityTypes.WOLF, new BlockPos(1, 1, 0));
            ally.tame(player);
            check(helper, player.isAlliedTo(ally), "wolf did not become an ally");
            float nearBefore = nearEnemy.getHealth();
            float farBefore = farEnemy.getHealth();
            float allyBefore = ally.getHealth();
            hit(level, target, player, 1.0F);
            check(helper, AeFrostbite.isFrozen(target), "shatter precondition did not freeze target");
            hit(level, target, player, 1.0F);
            check(helper, !target.isAlive() && target.getHealth() == 0.0F,
                "Next Frostbite hit did not shatter-kill frozen target");
            near(helper, nearEnemy.getHealth(), nearBefore, "shards dealt instant radius damage before flight");
            check(helper, level.getEntitiesOfClass(aetherial.enchant.FrostShard.class,
                target.getBoundingBox().inflate(4.0)).size() == 8, "shatter did not release eight physical shards");
            near(helper, farEnemy.getHealth(), farBefore, "out of range enemy");
            near(helper, ally.getHealth(), allyBefore, "allied wolf");
            check(helper, !AeFrostbite.isFrozen(target), "shatter did not consume freeze");
        } finally {
            AeFrostbite.forceFreezeRollForTests(oldRoll);
        }
        helper.succeed();
    }

    private static void bossOnlySlows(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double oldRoll = AeFrostbite.forceFreezeRollForTests(0.0);
        try {
            Player player = wielder(helper, 3, false);
            WitherBoss boss = helper.spawn(EntityTypes.WITHER, new BlockPos(0, 1, 0));
            boss.setInvulnerableTicks(0);
            double ordinary = boss.getAttributeValue(Attributes.MOVEMENT_SPEED);
            hit(level, boss, player, 1.0F);
            near(helper, boss.getAttributeValue(Attributes.MOVEMENT_SPEED),
                ordinary * (1.0 - AeConfig.FROSTBITE_SLOW_III.get()), "boss slow");
            check(helper, !AeFrostbite.isFrozen(boss), "boss was fully frozen");
            check(helper, boss.hasData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)
                && boss.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)
                    .coverage(level.getGameTime() + 10) > 0.0F, "Slow-only boss lost frost tint clock");
        } finally {
            AeFrostbite.forceFreezeRollForTests(oldRoll);
        }
        helper.succeed();
    }

    private static void allMobVisuals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long now = level.getGameTime();
        Player player = wielder(helper, 1, false);
        java.util.List<net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> types =
            java.util.List.of(EntityTypes.SKELETON, EntityTypes.SPIDER, EntityTypes.CREEPER, EntityTypes.COW);
        try {
            for (var type : types) {
                data.setGameTime(now);
                var mob = helper.spawn(type, new BlockPos(2, 1, 2));
                mob.setNoAi(true);
                hit(level, mob, player, 1.0F);
                check(helper, mob.hasData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL),
                    type + " did not receive Frostbite visual snapshot");
                var visual = mob.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL);
                check(helper, visual.coverage(now) == 0.0F && visual.coverage(now + 15) > 0.0F,
                    type + " tint did not build gradually");
                data.setGameTime(now + AeConfig.FROSTBITE_SLOW_TICKS.get());
                NeoForge.EVENT_BUS.post(new EntityTickEvent.Pre(mob));
                check(helper, mob.getData(aetherial.registry.AeAttachments.FROSTBITE_VISUAL)
                    .equals(aetherial.enchant.FrostbiteVisual.EMPTY), type + " retained expired tint");
                mob.discard();
            }
        } finally {
            data.setGameTime(now);
        }
        helper.succeed();
    }

    private static void nestedDamage(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        double oldRoll = AeFrostbite.forceFreezeRollForTests(0.0);
        try {
            Player player = wielder(helper, 3, true);
            Zombie target = unarmoredZombie(helper, new BlockPos(0, 1, 0));
            hit(level, target, player, 1.0F);
            check(helper, AeFrostbite.isFrozen(target), "echo's nested blow consumed first freeze");
            hit(level, target, player, 1.0F);
            check(helper, !target.isAlive(), "Frozen target survived shatter with Echo equipped");
            check(helper, !AeFrostbite.isFrozen(target), "nested damage refroze target");
        } finally {
            AeFrostbite.forceFreezeRollForTests(oldRoll);
        }
        helper.succeed();
    }

    private static void lethalShatter(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long now = level.getGameTime();
        double oldRoll = AeFrostbite.forceFreezeRollForTests(0.0);
        try {
            Player player = wielder(helper, 3, false);
            Zombie target = unarmoredZombie(helper, new BlockPos(2, 1, 2));
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            target.setHealth(200.0F);
            hit(level, target, player, 1.0F);
            check(helper, target.isAlive() && AeFrostbite.isFrozen(target), "First blow did not prepare live frozen target");
            target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
            target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 3));
            target.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(100.0);
            target.setAbsorptionAmount(100.0F);
            check(helper, target.getAbsorptionAmount() == 100.0F, "Durable fixture did not gain absorption");
            hit(level, target, player, 0.0F);
            check(helper, target.isAlive() && AeFrostbite.isFrozen(target), "A zero-damage blow shattered target");
            hit(level, target, player, 1.0F);
            check(helper, !target.isAlive() && target.getHealth() == 0.0F,
                "Armor, resistance, absorption or high health prevented instant shatter");
            check(helper, target.getLastHurtByPlayer() == player, "Shatter lost player kill credit");
            Zombie thawed = unarmoredZombie(helper, new BlockPos(0, 1, 2));
            thawed.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            thawed.setHealth(200.0F);
            hit(level, thawed, player, 1.0F);
            data.setGameTime(now + AeConfig.FROSTBITE_FREEZE_TICKS.get());
            AeFrostbite.forceFreezeRollForTests(1.0);
            hit(level, thawed, player, 1.0F);
            check(helper, thawed.isAlive(), "A blow after freeze expiry still killed instantly");
        } finally {
            data.setGameTime(now);
            AeFrostbite.forceFreezeRollForTests(oldRoll);
        }
        helper.succeed();
    }

    private static Player wielder(GameTestHelper helper, int tier, boolean echo) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        sword.enchant(registry.getOrThrow(AeEnchantments.FROSTBITE), tier);
        if (echo) sword.enchant(registry.getOrThrow(AeEnchantments.ECHO), 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        return player;
    }

    private static Zombie unarmoredZombie(GameTestHelper helper, BlockPos pos) {
        Zombie target = helper.spawn(EntityTypes.ZOMBIE, pos);
        target.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return target;
    }

    private static void hit(ServerLevel level, LivingEntity victim, Player player, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().playerAttack(player), amount);
    }

    private static void near(GameTestHelper helper, double actual, double expected, String label) {
        check(helper, Math.abs(actual - expected) < 0.06, label + ": expected " + expected + ", got " + actual);
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
