package aetherial.gametest;

import aetherial.enchant.FrostShard;
import aetherial.registry.AeEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Actual native projectile movement, swept collision and eligibility; no synthetic hit callbacks. */
public final class FrostShardTests {
    private FrostShardTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "frost_shard_physical_hit_and_wall_occlusion", FrostShardTests::hitAndWall);
        AeGameTest.register(event, "frost_shard_gravity_lifetime_and_close_render", FrostShardTests::physics);
        AeGameTest.register(event, "frost_shard_skips_owner_allies_and_source_target", FrostShardTests::allies);
    }

    private static void hitAndWall(GameTestHelper helper) {
        Player owner = owner(helper);
        Zombie source = zombie(helper, 0);
        Zombie victim = zombie(helper, 2);
        float before = victim.getHealth();
        FrostShard shard = launch(helper, owner, source, new Vec3(0.6, 0.04, 0.0));
        for (int i = 0; i < 7 && shard.isAlive(); i++) shard.tick();
        require(helper, Math.abs(before - victim.getHealth() - 2.0F) < 0.01F,
            "physical shard did not deal two damage on collision");
        require(helper, !shard.isAlive(), "physical shard survived impact");
        victim.invulnerableTime = 0;
        before = victim.getHealth();
        helper.setBlock(new BlockPos(1, 1, 0), Blocks.STONE);
        helper.setBlock(new BlockPos(1, 2, 0), Blocks.STONE);
        FrostShard blocked = launch(helper, owner, source, new Vec3(0.6, 0.04, 0.0));
        for (int i = 0; i < 7 && blocked.isAlive(); i++) blocked.tick();
        require(helper, !blocked.isAlive() && victim.getHealth() == before,
            "wall failed to absorb physical shard before enemy");
        helper.succeed();
    }

    private static void physics(GameTestHelper helper) {
        FrostShard shard = launch(helper, owner(helper), zombie(helper, 0), new Vec3(0.0, 0.2, 0.0));
        require(helper, shard.shouldRenderAtSqrDistance(1.0), "close burst hidden by vanilla first-tick rule");
        shard.tick();
        require(helper, shard.getDeltaMovement().y < 0.2 && shard.getDeltaMovement().y > 0.0,
            "shard did not use native gravity and drag");
        shard.setNoGravity(true);
        shard.setDeltaMovement(Vec3.ZERO);
        for (int i = 0; i <= FrostShard.MAX_LIFETIME && shard.isAlive(); i++) shard.tick();
        require(helper, !shard.isAlive(), "unhit shard outlived finite lifetime");
        helper.succeed();
    }

    private static void allies(GameTestHelper helper) {
        Player owner = owner(helper);
        Zombie source = zombie(helper, 0);
        var ally = helper.spawn(EntityTypes.WOLF, new BlockPos(1, 1, 0));
        ally.tame(owner);
        ally.setNoAi(true);
        float ownerHealth = owner.getHealth();
        float sourceHealth = source.getHealth();
        float allyHealth = ally.getHealth();
        FrostShard shard = launch(helper, owner, source, new Vec3(0.4, 0.04, 0.0));
        for (int i = 0; i < 8 && shard.isAlive(); i++) shard.tick();
        require(helper, owner.getHealth() == ownerHealth && source.getHealth() == sourceHealth
            && ally.getHealth() == allyHealth, "shard damaged owner, shattered mob or allied wolf");
        helper.succeed();
    }

    private static Player owner(GameTestHelper helper) {
        Player owner = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 position = helper.absoluteVec(new Vec3(0.5, 1.0, 2.5));
        owner.setPos(position);
        return owner;
    }

    private static Zombie zombie(GameTestHelper helper, int x) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(x, 1, 0));
        zombie.setNoAi(true);
        zombie.getAttribute(Attributes.ARMOR).setBaseValue(0.0);
        return zombie;
    }

    private static FrostShard launch(GameTestHelper helper, Player owner, Zombie source, Vec3 velocity) {
        FrostShard shard = AeEntities.FROST_SHARD.get().create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        if (shard == null) throw new IllegalStateException("missing frost shard entity");
        shard.launch(owner, source, velocity, 2.0F, 3.0);
        helper.getLevel().addFreshEntity(shard);
        return shard;
    }

    private static void require(GameTestHelper helper, boolean valid, String message) {
        if (!valid) helper.fail(message);
    }
}
