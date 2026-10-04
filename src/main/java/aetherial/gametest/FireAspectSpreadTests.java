package aetherial.gametest;

import java.util.UUID;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;

/** In-world checks for the native Fire Aspect ignition and its one-step level-III spread. */
public final class FireAspectSpreadTests {
    private static final BlockPos CENTER = new BlockPos(0, 1, 0);

    private FireAspectSpreadTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "fire_aspect_iii_keeps_overcap_and_backlash", FireAspectSpreadTests::definition);
        AeGameTest.register(event, "fire_aspect_iii_hostile_spread_has_radius_and_no_chain",
            FireAspectSpreadTests::hostilePrimary);
        AeGameTest.register(event, "fire_aspect_iii_passive_spread_excludes_allies",
            FireAspectSpreadTests::passivePrimary);
        AeGameTest.register(event, "fire_aspect_ii_and_raw_player_damage_do_not_spread",
            FireAspectSpreadTests::nativeEffectOnly);
        AeGameTest.register(event, "fire_aspect_iii_backlash_ignites_wielder_without_spread",
            FireAspectSpreadTests::backlash);
    }

    private static void definition(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var fire = access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FIRE_ASPECT);
        check(helper, fire.value().getMaxLevel() == 2 && AeCeilings.ceilingFor(access, fire) == 3,
            "Fire Aspect vanilla max II or over-cap ceiling III changed");
        check(helper, !AeBacklash.canBacklash(access, fire, 2) && AeBacklash.canBacklash(access, fire, 3),
            "Fire Aspect over-cap backlash changed");
        check(helper, aetherial.enchant.AeWidenings.canPlace(access, fire, new ItemStack(Items.IRON_AXE)),
            "Fire Aspect no longer works on axes");
        helper.succeed();
    }

    private static void hostilePrimary(GameTestHelper helper) {
        TestAttacker attacker = attacker(helper, 3);
        Zombie primary = helper.spawn(EntityTypes.ZOMBIE, CENTER);
        Zombie nearHostile = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));
        Cow nearPassive = helper.spawn(EntityTypes.COW, new BlockPos(-1, 1, 0));
        Zombie secondRing = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(2, 1, 0));
        try {
            attack(helper, attacker, primary);
            check(helper, primary.getRemainingFireTicks() >= 240, "native level-III burn was not 12 seconds");
            check(helper, nearHostile.getRemainingFireTicks() == 80,
                "nearby hostile did not receive four seconds of spread fire");
            check(helper, nearPassive.getRemainingFireTicks() <= 0,
                "hostile primary spread to a passive mob");
            check(helper, secondRing.getRemainingFireTicks() <= 0,
                "spread traveled beyond 1.5 blocks or propagated from its neighbor");
            helper.succeed();
        } finally {
            attacker.discard();
        }
    }

    private static void passivePrimary(GameTestHelper helper) {
        TestAttacker attacker = attacker(helper, 3);
        Cow primary = helper.spawn(EntityTypes.COW, CENTER);
        Zombie nearHostile = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));
        Cow nearPassive = helper.spawn(EntityTypes.COW, new BlockPos(-1, 1, 0));
        Wolf ally = helper.spawn(EntityTypes.WOLF, new BlockPos(0, 1, 1));
        ally.tame(attacker);
        try {
            check(helper, attacker.isAlliedTo(ally), "ally fixture did not form");
            attack(helper, attacker, primary);
            check(helper, primary.getRemainingFireTicks() >= 240, "passive primary missed native Fire Aspect");
            check(helper, nearHostile.getRemainingFireTicks() == 80,
                "passive primary did not spread to a hostile neighbor");
            check(helper, nearPassive.getRemainingFireTicks() == 80,
                "passive primary did not spread to a passive neighbor");
            check(helper, ally.getRemainingFireTicks() <= 0, "spread ignited an allied wolf");
            helper.succeed();
        } finally {
            attacker.discard();
        }
    }

    private static void nativeEffectOnly(GameTestHelper helper) {
        TestAttacker attacker = attacker(helper, 2);
        Zombie primary = helper.spawn(EntityTypes.ZOMBIE, CENTER);
        Zombie neighbor = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));
        try {
            attack(helper, attacker, primary);
            check(helper, primary.getRemainingFireTicks() >= 160, "vanilla Fire Aspect II failed to ignite");
            check(helper, neighbor.getRemainingFireTicks() <= 0, "Fire Aspect II spread fire");

            attacker.setItemSlot(EquipmentSlot.MAINHAND, fireAxe(helper, 3));
            Zombie directVictim = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 2));
            Zombie directNeighbor = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 2));
            check(helper, directVictim.hurtServer(helper.getLevel(),
                helper.getLevel().damageSources().playerAttack(attacker), 2.0F),
                "direct damage fixture failed");
            check(helper, directVictim.getRemainingFireTicks() <= 0
                && directNeighbor.getRemainingFireTicks() <= 0,
                "raw secondary damage synthesized native Fire Aspect ignition");
            helper.succeed();
        } finally {
            attacker.discard();
        }
    }

    private static void backlash(GameTestHelper helper) {
        var previous = aetherial.enchant.AeBacklashDice.heldRolls();
        TestAttacker attacker = attacker(helper, 3);
        Zombie primary = helper.spawn(EntityTypes.ZOMBIE, CENTER);
        Zombie neighbor = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));
        float health = primary.getHealth();
        try {
            aetherial.enchant.AeBacklashDice.hold(aetherial.enchant.AeBacklashDice.ALWAYS);
            attacker.charge(100);
            attacker.attack(primary);
            check(helper, attacker.isOnFire() && primary.getHealth() == health
                && !primary.isOnFire() && !neighbor.isOnFire(),
                "Fire Aspect backlash failed to ignite wielder or leaked primary/spread effects");
        } finally {
            aetherial.enchant.AeBacklashDice.hold(previous);
            attacker.discard();
        }
        helper.succeed();
    }

    private static TestAttacker attacker(GameTestHelper helper, int fireLevel) {
        TestAttacker player = new TestAttacker(helper.getLevel());
        BlockPos pos = helper.absolutePos(CENTER);
        player.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        player.setOnGround(true);
        player.setItemSlot(EquipmentSlot.MAINHAND, fireAxe(helper, fireLevel));
        return player;
    }

    private static ItemStack fireAxe(GameTestHelper helper, int level) {
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.FIRE_ASPECT), level);
        return axe;
    }

    private static void attack(GameTestHelper helper, TestAttacker attacker, Mob victim) {
        float health = victim.getHealth();
        attacker.charge(100);
        attacker.attack(victim);
        check(helper, victim.getHealth() < health, "native melee hit did not land");
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }

    private static final class TestAttacker extends ServerPlayer {
        private TestAttacker(ServerLevel level) {
            super(level.getServer(), level, new GameProfile(UUID.randomUUID(), "fire-aspect-test"),
                ClientInformation.createDefault());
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
