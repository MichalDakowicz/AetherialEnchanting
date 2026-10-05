package aetherial.gametest;

import java.util.UUID;
import java.lang.reflect.Constructor;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.illager.Pillager;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeEnchantmentProfile;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFrostbite;
import aetherial.enchant.AeStagger;
import aetherial.enchant.AePilferHandler;
import aetherial.enchant.StaggerRules;
import aetherial.mixin.LivingEntityStaggerItemUseInvoker;

/** World checks for real damage-event eligibility and vanilla attack goals. */
public final class StaggerTests {
    private StaggerTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "stagger_phantom_half_rate_attack_timer", StaggerTests::phantomCadence);
        AeGameTest.register(event, "stagger_special_mob_attack_hooks_load_on_server", StaggerTests::specialMobHooks);
        AeGameTest.register(event, "stagger_definition_and_boss_immunity", StaggerTests::definition);
        AeGameTest.register(event, "stagger_only_successful_primary_melee_can_proc", StaggerTests::primaryHit);
        AeGameTest.register(event, "stagger_window_refreshes_and_expires", StaggerTests::expiry);
        AeGameTest.register(event, "stagger_movement_expires_without_attack_poll", 80,
            StaggerTests::movementExpiry);
        AeGameTest.register(event, "stagger_slows_real_melee_attempts", StaggerTests::meleeCadence);
        AeGameTest.register(event, "stagger_slows_real_ranged_launches", StaggerTests::rangedCadence);
        AeGameTest.register(event, "stagger_slows_blaze_fireball_bursts", StaggerTests::blazeCadence);
        AeGameTest.register(event, "stagger_slows_skeleton_and_pillager_draw_progress",
            StaggerTests::weaponDraw);
    }

    private static void phantomCadence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData)level.getLevelData();
        long original = level.getGameTime();
        try {
            data.setGameTime(1000);
            var ordinary = helper.spawn(EntityTypes.PHANTOM, new BlockPos(0, 2, 0));
            var slowed = helper.spawn(EntityTypes.PHANTOM, new BlockPos(5, 2, 0));
            var target = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(3, 1, 0));
            ordinary.setTarget(target);
            slowed.setTarget(target);
            Class<?> type = Class.forName("net.minecraft.world.entity.monster.Phantom$PhantomAttackStrategyGoal");
            Constructor<?> constructor = type.getDeclaredConstructor(net.minecraft.world.entity.monster.Phantom.class);
            constructor.setAccessible(true);
            Goal normalGoal = (Goal)constructor.newInstance(ordinary);
            Goal slowGoal = (Goal)constructor.newInstance(slowed);
            check(helper, !normalGoal.requiresUpdateEveryTick(), "Phantom goal no longer uses half-rate native clock");
            normalGoal.start();
            slowGoal.start();
            var timer = type.getDeclaredField("nextSweepTick");
            timer.setAccessible(true);
            timer.setInt(normalGoal, 100);
            timer.setInt(slowGoal, 100);
            AeStagger.apply(slowed, StaggerRules.slow(1));
            for (int tick = 1000; tick < 1060; tick += 2) {
                data.setGameTime(tick);
                normalGoal.tick();
                slowGoal.tick();
            }
            check(helper, timer.getInt(normalGoal) == 70 && timer.getInt(slowGoal) == 78,
                "Phantom 25% slowdown aliased against half-rate native ticks: normal="
                    + timer.getInt(normalGoal) + " staggered=" + timer.getInt(slowGoal));
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Unable to exercise vanilla Phantom attack timer", error);
        } finally { data.setGameTime(original); }
        helper.succeed();
    }

    private static void specialMobHooks(GameTestHelper helper) {
        // The representative attack tests do not construct every private goal class. Constructing their
        // real owning mobs forces all additional mixins to bind on a dedicated server before shipping.
        for (var type : new net.minecraft.world.entity.EntityType<?>[] {
                EntityTypes.GHAST, EntityTypes.GUARDIAN, EntityTypes.OCELOT, EntityTypes.PHANTOM,
                EntityTypes.VEX, EntityTypes.SLIME, EntityTypes.MAGMA_CUBE, EntityTypes.SHULKER,
                EntityTypes.PIGLIN, EntityTypes.EVOKER, EntityTypes.ILLUSIONER}) {
            var created = type.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            check(helper, created instanceof net.minecraft.world.entity.Mob, "special attack fixture did not construct " + type);
            var mob = (net.minecraft.world.entity.Mob)created;
            AeStagger.apply(mob, StaggerRules.slow(3));
            check(helper, AeStagger.active(mob) && AeStagger.holdAttackTick(mob), "special mob rejected attack clock: " + type);
            mob.discard();
        }
        helper.succeed();
    }

    private static void definition(GameTestHelper helper) {
        Holder<Enchantment> stagger = enchantment(helper);
        var access = helper.getLevel().registryAccess();
        check(helper, stagger.value().getMaxLevel() == 3 && !AeEnchantmentProfile.isAetherial(stagger)
                && !AeEnchantmentProfile.isRune(stagger), "Stagger must be a three-level Standard Book");
        for (int level = 1; level <= 3; level++) {
            check(helper, !AeBacklash.canBacklash(access, stagger, level),
                "Stagger unexpectedly backlashes at level " + level);
        }
        check(helper, !stagger.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && !stagger.is(EnchantmentTags.ON_RANDOM_LOOT), "Stagger lost altar-only access");
        check(helper, new ItemStack(Items.DIAMOND_SWORD).supportsEnchantment(stagger)
                && new ItemStack(Items.DIAMOND_AXE).supportsEnchantment(stagger)
                && !new ItemStack(Items.BOW).supportsEnchantment(stagger),
            "Stagger support must be swords and axes");
        check(helper, EnchantmentHelper.createBook(new EnchantmentInstance(stagger, 1))
                .is(Items.ENCHANTED_BOOK), "Stagger must use a standard enchanted book");

        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        var wither = EntityTypes.WITHER.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        var dragon = EntityTypes.ENDER_DRAGON.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        var warden = EntityTypes.WARDEN.create(helper.getLevel(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        check(helper, AeStagger.eligibleVictim(zombie), "ordinary mob was immune");
        check(helper, wither != null && !AeStagger.eligibleVictim(wither)
                && dragon != null && !AeStagger.eligibleVictim(dragon)
                && warden != null && !AeStagger.eligibleVictim(warden),
            "Wither, Dragon or Warden was not immune");
        AeStagger.apply(wither, 0.55);
        AeStagger.apply(dragon, 0.55);
        AeStagger.apply(warden, 0.55);
        check(helper, !AeStagger.active(wither) && !AeStagger.active(dragon)
                && !AeStagger.active(warden), "Stagger state applied to a boss");
        check(helper, !hasStaggerMovement(wither) && !hasStaggerMovement(dragon)
                && !hasStaggerMovement(warden),
            "Stagger movement modifier applied to an immune boss");
        check(helper, !AeStagger.eligibleVictim(new TestAttacker(helper.getLevel())),
            "another player was eligible for Stagger");
        helper.succeed();
    }

    private static void primaryHit(GameTestHelper helper) {
        double prior = AeStagger.forceRollForTests(0.0);
        try {
            TestAttacker player = wielder(helper, 2);
            Zombie primary = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
            check(helper, hit(player, primary) && AeStagger.active(primary),
                "successful primary sword hit did not apply Stagger");
            var speed = primary.getAttribute(Attributes.MOVEMENT_SPEED);
            check(helper, speed.hasModifier(AeStagger.SLOW_ID)
                && speed.getModifier(AeStagger.SLOW_ID).amount() == -StaggerRules.slow(2),
                "successful primary hit did not slow movement at its enchantment level");

            Zombie attributed = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 1));
            check(helper, attributed.hurtServer(helper.getLevel(),
                helper.getLevel().damageSources().playerAttack(player), 2.0F),
                "attributed damage fixture did not land");
            check(helper, !AeStagger.active(attributed),
                "player-attributed damage outside primary attack applied Stagger");

            Zombie swept = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 2));
            check(helper, AePilferHandler.duringSweep(() -> hit(player, swept))
                    && !AeStagger.active(swept), "sweep hit applied Stagger");

            Zombie invulnerable = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));
            invulnerable.setInvulnerable(true);
            check(helper, !hit(player, invulnerable) && !AeStagger.active(invulnerable),
                "failed primary hit applied Stagger");

            AeStagger.forceRollForTests(1.0);
            Zombie unlucky = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 1));
            check(helper, hit(player, unlucky) && !AeStagger.active(unlucky),
                "roll outside Stagger chance applied the effect");
        } finally {
            AeStagger.forceRollForTests(prior);
        }
        helper.succeed();
    }

    private static void expiry(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long original = level.getGameTime();
        try {
            data.setGameTime(1000);
            Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
            var speed = zombie.getAttribute(Attributes.MOVEMENT_SPEED);
            double baseSpeed = speed.getValue();
            AeStagger.apply(zombie, 0.25);
            check(helper, AeStagger.active(zombie), "Stagger did not start");
            check(helper, speed.hasModifier(AeStagger.SLOW_ID)
                && Math.abs(speed.getValue() - baseSpeed * 0.75) < 1.0E-8,
                "level I Stagger did not slow movement by 25%");
            data.setGameTime(1030);
            speed.addOrUpdateTransientModifier(new AttributeModifier(AeFrostbite.SLOW_ID, -0.25,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            AeStagger.apply(zombie, 0.55);
            check(helper, speed.hasModifier(AeStagger.SLOW_ID) && speed.hasModifier(AeFrostbite.SLOW_ID)
                && Math.abs(speed.getValue() - baseSpeed * 0.45 * 0.75) < 1.0E-8,
                "stronger Stagger did not refresh movement or coexist with Frostbite");
            int held = 0;
            for (int tick = 1030; tick < 1090; tick++) {
                data.setGameTime(tick);
                if (AeStagger.holdAttackTick(zombie)) {
                    held++;
                }
            }
            check(helper, held == 33, "renewed level III slow did not hold 55% of attack ticks");
            data.setGameTime(1085);
            check(helper, AeStagger.adjustedBrainCooldown(zombie, 20) == 22,
                "brain melee cooldown overran the remaining effect window");
            data.setGameTime(1090);
            check(helper, !AeStagger.active(zombie) && !AeStagger.holdAttackTick(zombie),
                "Stagger remained after its three-second window");
            check(helper, !speed.hasModifier(AeStagger.SLOW_ID) && speed.hasModifier(AeFrostbite.SLOW_ID)
                && Math.abs(speed.getValue() - baseSpeed * 0.75) < 1.0E-8,
                "Stagger expiry removed Frostbite or retained its own movement penalty");
            speed.removeModifier(AeFrostbite.SLOW_ID);
            check(helper, AeStagger.adjustedBrainCooldown(zombie, 20) == 20,
                "brain melee cooldown remained slow after expiry");
        } finally {
            data.setGameTime(original);
        }
        helper.succeed();
    }

    private static void movementExpiry(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        var speed = zombie.getAttribute(Attributes.MOVEMENT_SPEED);
        AeStagger.apply(zombie, StaggerRules.slow(2));
        check(helper, speed.hasModifier(AeStagger.SLOW_ID), "Stagger movement modifier was never applied");
        AeStagger.apply(zombie, StaggerRules.slow(1));
        check(helper, speed.getModifier(AeStagger.SLOW_ID).amount() == -StaggerRules.slow(2),
            "a weaker reproc replaced the active movement slowdown");
        helper.runAfterDelay(StaggerRules.DURATION_TICKS + 1, () -> {
            // No attack-goal or active() query occurs between application and this check: the entity tick
            // must clear movement on time even when a mob never attempts to attack again.
            check(helper, !speed.hasModifier(AeStagger.SLOW_ID),
                "Stagger movement penalty survived expiry without an attack poll");
            helper.succeed();
        });
    }

    private static boolean hasStaggerMovement(net.minecraft.world.entity.Mob mob) {
        var speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(AeStagger.SLOW_ID);
    }

    private static void meleeCadence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long original = level.getGameTime();
        try {
            for (int x = -1; x <= 7; x++) {
                helper.setBlock(new BlockPos(x, 0, 0), Blocks.STONE);
            }
            data.setGameTime(1000);
            Zombie ordinary = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
            IronGolem ordinaryTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(1, 1, 0));
            Zombie slowed = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(5, 1, 0));
            IronGolem slowedTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(6, 1, 0));
            ordinary.setTarget(ordinaryTarget);
            slowed.setTarget(slowedTarget);
            MeleeAttackGoal normalGoal = new MeleeAttackGoal(ordinary, 1.0, true);
            MeleeAttackGoal slowGoal = new MeleeAttackGoal(slowed, 1.0, true);
            check(helper, normalGoal.canUse() && slowGoal.canUse(), "melee goal fixture could not start");
            normalGoal.start();
            slowGoal.start();
            AeStagger.apply(slowed, StaggerRules.slow(3));
            int normalHits = 0;
            int slowHits = 0;
            for (int tick = 1000; tick < 1060; tick++) {
                data.setGameTime(tick);
                ordinaryTarget.invulnerableTime = 0;
                slowedTarget.invulnerableTime = 0;
                float normalHealth = ordinaryTarget.getHealth();
                float slowHealth = slowedTarget.getHealth();
                normalGoal.tick();
                slowGoal.tick();
                if (ordinaryTarget.getHealth() < normalHealth) normalHits++;
                if (slowedTarget.getHealth() < slowHealth) slowHits++;
            }
            check(helper, normalHits >= 2 && slowHits > 0 && slowHits < normalHits,
                "real melee cadence did not slow: normal=" + normalHits + " staggered=" + slowHits);
        } finally {
            data.setGameTime(original);
        }
        helper.succeed();
    }

    private static void rangedCadence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long original = level.getGameTime();
        try {
            data.setGameTime(1000);
            SnowGolem ordinary = helper.spawn(EntityTypes.SNOW_GOLEM, new BlockPos(0, 1, 0));
            Zombie ordinaryTarget = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 0));
            SnowGolem slowed = helper.spawn(EntityTypes.SNOW_GOLEM, new BlockPos(0, 1, 3));
            Zombie slowedTarget = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(3, 1, 3));
            ordinary.setTarget(ordinaryTarget);
            slowed.setTarget(slowedTarget);
            check(helper, ordinary.getSensing().hasLineOfSight(ordinaryTarget)
                && slowed.getSensing().hasLineOfSight(slowedTarget),
                "ranged fixture lane lost line of sight before attack timing began");
            RangedAttackGoal normalGoal = new RangedAttackGoal(ordinary, 1.0, 10, 16.0F);
            RangedAttackGoal slowGoal = new RangedAttackGoal(slowed, 1.0, 10, 16.0F);
            check(helper, normalGoal.canUse() && slowGoal.canUse(), "ranged goal fixture could not start");
            AeStagger.apply(slowed, StaggerRules.slow(3));
            for (int tick = 1000; tick < 1060; tick++) {
                data.setGameTime(tick);
                normalGoal.tick();
                slowGoal.tick();
            }
            AABB search = new AABB(helper.absolutePos(new BlockPos(0, 1, 0))).inflate(20);
            int normalShots = level.getEntitiesOfClass(Snowball.class, search,
                snowball -> snowball.getOwner() == ordinary).size();
            int slowShots = level.getEntitiesOfClass(Snowball.class, search,
                snowball -> snowball.getOwner() == slowed).size();
            check(helper, normalShots >= 3 && slowShots > 0 && slowShots < normalShots,
                "real ranged launches did not slow: normal=" + normalShots + " staggered=" + slowShots);
            level.getEntitiesOfClass(Snowball.class, search,
                snowball -> snowball.getOwner() == ordinary || snowball.getOwner() == slowed)
                .forEach(Snowball::discard);
        } finally {
            data.setGameTime(original);
        }
        helper.succeed();
    }

    private static void blazeCadence(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long original = level.getGameTime();
        try {
            data.setGameTime(1000);
            Blaze ordinary = helper.spawn(EntityTypes.BLAZE, new BlockPos(0, 2, 0));
            IronGolem ordinaryTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 0));
            Blaze slowed = helper.spawn(EntityTypes.BLAZE, new BlockPos(0, 2, 3));
            IronGolem slowedTarget = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(3, 2, 3));
            ordinary.setTarget(ordinaryTarget);
            slowed.setTarget(slowedTarget);
            check(helper, ordinary.getSensing().hasLineOfSight(ordinaryTarget)
                && slowed.getSensing().hasLineOfSight(slowedTarget),
                "Blaze fixture lane lost line of sight before attack timing began");
            Goal normalGoal = blazeGoal(ordinary);
            Goal slowGoal = blazeGoal(slowed);
            check(helper, normalGoal.canUse() && slowGoal.canUse(), "blaze goals could not start");
            normalGoal.start();
            slowGoal.start();
            AeStagger.apply(slowed, StaggerRules.slow(3));
            for (int tick = 1000; tick < 1100; tick++) {
                data.setGameTime(tick);
                normalGoal.tick();
                slowGoal.tick();
            }
            AABB search = new AABB(helper.absolutePos(new BlockPos(0, 2, 0))).inflate(20);
            int normalShots = level.getEntitiesOfClass(SmallFireball.class, search,
                fireball -> fireball.getOwner() == ordinary).size();
            int slowShots = level.getEntitiesOfClass(SmallFireball.class, search,
                fireball -> fireball.getOwner() == slowed).size();
            check(helper, normalShots >= 3 && slowShots > 0 && slowShots < normalShots,
                "Blaze fireball cadence did not slow: normal=" + normalShots + " staggered=" + slowShots);
            level.getEntitiesOfClass(SmallFireball.class, search,
                fireball -> fireball.getOwner() == ordinary || fireball.getOwner() == slowed)
                .forEach(SmallFireball::discard);
        } finally {
            data.setGameTime(original);
        }
        helper.succeed();
    }

    private static void weaponDraw(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerLevelData data = (ServerLevelData) level.getLevelData();
        long original = level.getGameTime();
        try {
            data.setGameTime(1000);
            Skeleton normalBow = helper.spawn(EntityTypes.SKELETON, new BlockPos(0, 2, 0));
            Skeleton slowBow = helper.spawn(EntityTypes.SKELETON, new BlockPos(2, 2, 0));
            Pillager normalCrossbow = helper.spawn(EntityTypes.PILLAGER, new BlockPos(0, 2, 4));
            Pillager slowCrossbow = helper.spawn(EntityTypes.PILLAGER, new BlockPos(2, 2, 4));
            normalBow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            slowBow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            normalCrossbow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CROSSBOW));
            slowCrossbow.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CROSSBOW));
            for (var mob : new net.minecraft.world.entity.Mob[] {
                    normalBow, slowBow, normalCrossbow, slowCrossbow}) {
                mob.startUsingItem(InteractionHand.MAIN_HAND);
                check(helper, mob.isUsingItem(), "draw fixture did not start item use");
            }
            AeStagger.apply(slowBow, StaggerRules.slow(3));
            AeStagger.apply(slowCrossbow, StaggerRules.slow(3));
            for (int tick = 1000; tick < 1020; tick++) {
                data.setGameTime(tick);
                for (var mob : new net.minecraft.world.entity.Mob[] {
                        normalBow, slowBow, normalCrossbow, slowCrossbow}) {
                    ((LivingEntityStaggerItemUseInvoker) mob).aetherial$updateUsingItem(mob.getUseItem());
                }
            }
            check(helper, normalBow.getTicksUsingItem() == 20 && slowBow.getTicksUsingItem() == 9,
                "Skeleton bow draw did not respect 55% slowdown: normal="
                    + normalBow.getTicksUsingItem() + " slow=" + slowBow.getTicksUsingItem());
            check(helper, normalCrossbow.getTicksUsingItem() == 20
                    && slowCrossbow.getTicksUsingItem() == 9,
                "Pillager crossbow draw did not respect 55% slowdown: normal="
                    + normalCrossbow.getTicksUsingItem() + " slow=" + slowCrossbow.getTicksUsingItem());
        } finally {
            data.setGameTime(original);
        }
        helper.succeed();
    }

    private static Goal blazeGoal(Blaze blaze) {
        try {
            Class<?> type = Class.forName("net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal");
            Constructor<?> constructor = type.getDeclaredConstructor(Blaze.class);
            constructor.setAccessible(true);
            return (Goal) constructor.newInstance(blaze);
        } catch (ReflectiveOperationException error) {
            throw new AssertionError("Unable to construct vanilla Blaze attack goal", error);
        }
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.STAGGER);
    }

    private static TestAttacker wielder(GameTestHelper helper, int level) {
        TestAttacker player = new TestAttacker(helper.getLevel());
        BlockPos pos = helper.absolutePos(new BlockPos(0, 1, 0));
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(enchantment(helper), level);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        return player;
    }

    private static boolean hit(TestAttacker player, Zombie victim) {
        victim.invulnerableTime = 0;
        float before = victim.getHealth();
        player.charge(100);
        player.attack(victim);
        return victim.getHealth() < before;
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }

    private static final class TestAttacker extends ServerPlayer {
        private TestAttacker(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "stagger-test"),
                ClientInformation.createDefault());
            GameType.SURVIVAL.updatePlayerAbilities(this.getAbilities());
        }

        @Override
        public GameType gameMode() {
            return GameType.SURVIVAL;
        }

        @Override
        public boolean isClientAuthoritative() {
            return false;
        }

        private void charge(int ticks) {
            this.attackStrengthTicker = ticks;
        }
    }
}
