package aetherial.gametest;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePearlshot;
import aetherial.enchant.LandmarkBallistics;
import aetherial.enchant.LandmarkPrediction;
import aetherial.registry.AeAttachments;

/**
 * Landmark held to the game: each case asks {@link LandmarkPrediction} where a shot will land, then fires a real
 * projectile of the same kind from the same mock pose with the spread taken out, ticks it until it strikes
 * something, and requires the two points to agree.
 *
 * <p><b>A real projectile rather than expected coordinates</b>, because Landmark's whole claim is "this is where
 * the game will put it", and the game is the only oracle that claim can be checked against. Coordinates worked
 * out by hand would test the predictor against its author's reading of {@code AbstractArrow.tick} — which is
 * exactly the reading that produced the draft's wrong water order.
 *
 * <p><b>The projectile is never added to the level; it is ticked by hand</b>, each tick doing what
 * {@code ServerLevel.tickNonPassenger} does — old position, {@code tickCount}, {@code tick()} — so the entity margin
 * the game derives from {@code tickCount} is the one the prediction derives from its own count. Added, it would
 * also be ticked by the runner on the next game tick, and would sit in padding chunks nothing force-loads.
 *
 * <p>Shots run down relative x = -3, clear of the barrier ring round the structure column, which is a wall to a
 * ray (API notes, "the forced column comes boxed in barriers"). Only the mob stands on the column, because it is
 * the one thing the prediction has to find with an entity query, and only the forced chunk is sure to answer one.
 *
 * <p>Each landing is also checked against the surface it was built to hit. Agreement alone would pass a test in
 * which both flights sailed out of the box and struck the same distant grass.
 */
public final class LandmarkTests {
    /**
     * How far apart the predicted and real impacts may be. Both follow the same arithmetic, and in every case here
     * they agree to the last bit; the allowance is for the one intended difference, a crossbow arrow's launch
     * vector, which the game rounds through JOML floats and the prediction does not, and which only an
     * off-axis aim could expose. The draft's water order missed by two blocks.
     */
    private static final double TOLERANCE = 0.02;

    private LandmarkTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "landmark_air_shots_land_where_real_arrows_do", LandmarkTests::airShots);
        AeGameTest.register(event, "landmark_underwater_arrow_lands_where_a_real_one_does",
            helper -> underwater(helper, false));
        AeGameTest.register(event, "landmark_underwater_bubblestream_arrow_lands_where_a_real_one_does",
            helper -> underwater(helper, true));
        AeGameTest.register(event, "landmark_pearlshot_pearls_land_where_real_pearls_do", LandmarkTests::pearls);
        AeGameTest.register(event, "landmark_marks_a_mob_in_the_path_not_the_wall_behind_it", LandmarkTests::mob);
        AeGameTest.register(event, "landmark_follows_a_lob_over_the_build_limit", LandmarkTests::overTheTop);
    }

    /** A full-draw bow into a floor and a crossbow into a wall, plus the definition the siblings all check. */
    private static void airShots(GameTestHelper helper) {
        Holder<Enchantment> landmark = enchantment(helper, AeEnchantments.LANDMARK);
        if (landmark.value().getMaxLevel() != 1
                || !new ItemStack(Items.BOW).supportsEnchantment(landmark)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(landmark)) {
            helper.fail(Component.literal("Landmark must be a single level on bows and crossbows"));
        }
        if (landmark.is(EnchantmentTags.IN_ENCHANTING_TABLE) || landmark.is(EnchantmentTags.ON_RANDOM_LOOT)
                || landmark.is(EnchantmentTags.TRADEABLE)) {
            helper.fail(Component.literal("Landmark must come from the altar alone"));
        }
        if (AeCeilings.declaredFor(helper.getLevel().registryAccess(), landmark).isPresent()
                || AeBacklash.declaredFor(helper.getLevel().registryAccess(), landmark).isPresent()) {
            helper.fail(Component.literal("Landmark must declare neither an over-cap ceiling nor a backlash"));
        }

        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-3, -2, -4), new BlockPos(-3, -2, 4), Blocks.STONE);
        fill(helper, new BlockPos(-3, 2, 4), new BlockPos(-3, 4, 4), Blocks.STONE);

        Player archer = shooter(helper, new BlockPos(-3, 2, -4), 35.0F, 0.0F);
        ItemStack bow = enchanted(helper, Items.BOW, AeEnchantments.LANDMARK);
        Vec3 predicted = LandmarkPrediction.firstImpact(helper.getLevel(), archer, 3.0F, false, false, true);
        Vec3 real = land(helper, "full-draw bow", bowArrow(helper, archer, bow, 3.0F)).point();
        agree(helper, "full-draw bow", predicted, real);
        onFloor(helper, "full-draw bow", real, -2);

        Player crossbowman = shooter(helper, new BlockPos(-3, 2, -4), 0.0F, 0.0F);
        ItemStack crossbow = enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK);
        predicted = LandmarkPrediction.firstImpact(helper.getLevel(), crossbowman, 3.15F, false, false, false);
        real = land(helper, "crossbow", crossbowArrow(helper, crossbowman, crossbow)).point();
        agree(helper, "crossbow", predicted, real);
        if (Math.abs(real.z - helper.absolutePos(new BlockPos(-3, 2, 4)).getZ()) > 1.0E-3) {
            helper.fail(Component.literal("the crossbow arrow missed the wall it was aimed at: " + relative(helper,
                real)));
        }
        helper.succeed();
    }

    /**
     * A half-draw bow shot angled down through a pool onto its floor. Slow and long, so the arrow spends twenty
     * ticks in the water and every tick's order counts: dragging before the step lands a block short, treating the
     * first tick as a water tick lands a block short, and the draft, which did both, landed 2.14 blocks short.
     */
    private static void underwater(GameTestHelper helper, boolean bubblestream) {
        String shot = bubblestream ? "underwater Bubblestream arrow" : "underwater arrow";
        loadPaddedChunks(helper);
        BlockPos poolFrom = new BlockPos(-4, -3, -4);
        BlockPos poolTo = new BlockPos(-2, 4, 4);
        fill(helper, new BlockPos(-4, -4, -4), new BlockPos(-2, -4, 4), Blocks.STONE);
        fill(helper, poolFrom, poolTo, Blocks.WATER);
        try {
            Player archer = shooter(helper, new BlockPos(-3, 0, -4), 30.0F, 0.0F);
            ItemStack bow = bubblestream
                ? enchanted(helper, Items.BOW, AeEnchantments.LANDMARK, AeEnchantments.BUBBLESTREAM)
                : enchanted(helper, Items.BOW, AeEnchantments.LANDMARK);
            float speed = BowItem.getPowerForTime(10) * 3.0F;
            Vec3 predicted = LandmarkPrediction.firstImpact(helper.getLevel(), archer, speed, false, bubblestream,
                true);

            Arrow arrow = bowArrow(helper, archer, bow, speed);
            // The spawn hook is where Bubblestream marks an arrow; without it this case would fly a plain arrow
            // and compare it against a Bubblestream prediction.
            arrow.applyOnProjectileSpawned(helper.getLevel(), new ItemStack(Items.ARROW));
            if (arrow.getData(AeAttachments.BUBBLESTREAM_ARROW.get()) != bubblestream) {
                helper.fail(Component.literal(shot + ": the real arrow's Bubblestream mark is wrong"));
            }
            Vec3 real = land(helper, shot, arrow).point();
            agree(helper, shot, predicted, real);
            onFloor(helper, shot, real, -4);
        } finally {
            // Sources left behind would flow out of the box over the next ticks, towards other tests' ground.
            fill(helper, poolFrom, poolTo, Blocks.AIR);
        }
        helper.succeed();
    }

    /**
     * Pearlshot's two pearls, each on the path it really takes: a bow pearl from a short draw, launched as the bow
     * launches it, and a crossbow pearl lobbed nearly straight up, launched as {@code AePearlshot.shootCrossbow}
     * launches it. Both are long flights on purpose — flown as arrows, the bow pearl lands two thirds of a block
     * short and the lob three quarters, where a full-power shot across this box would differ by less than the
     * tolerance and prove nothing about the pearl's order.
     *
     * <p>Each pearl's owner is cleared after launch, so its landing only discards it: owned by the mock player, it
     * would teleport that player, which is noise in a test about where it came down. The owner takes no part in the
     * flight itself; its one role, in {@code canHitEntity}, is sparing the owner's own vehicle stack, and the mock
     * player is not in the level for any query to find.
     */
    private static void pearls(GameTestHelper helper) {
        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-3, -2, -4), new BlockPos(-3, -2, 4), Blocks.STONE);

        Player archer = pearlThrower(helper, 20.0F);
        ItemStack bow = enchanted(helper, Items.BOW, AeEnchantments.LANDMARK, AeEnchantments.PEARLSHOT);
        archer.setItemInHand(InteractionHand.MAIN_HAND, bow);
        if (!AePearlshot.active(archer, bow)) {
            helper.fail(Component.literal("a crouching archer with a pearl in hand does not meet Pearlshot's test"));
        }
        float speed = BowItem.getPowerForTime(5) * 3.0F;
        Vec3 predicted = LandmarkPrediction.firstImpact(helper.getLevel(), archer, speed, true, false, true);
        ThrownEnderpearl pearl = AePearlshot.create(helper.getLevel(), archer);
        pearl.shootFromRotation(archer, archer.getXRot(), archer.getYRot(), 0.0F, speed, 0.0F);
        pearl.setOwner((Entity)null);
        Vec3 real = land(helper, "bow pearl", pearl).point();
        agree(helper, "bow pearl", predicted, real);
        onFloor(helper, "bow pearl", real, -2);

        Player crossbowman = pearlThrower(helper, -89.0F);
        ItemStack crossbow = enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK, AeEnchantments.PEARLSHOT);
        crossbowman.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        predicted = LandmarkPrediction.firstImpact(helper.getLevel(), crossbowman, 3.15F, true, false, false);
        pearl = AePearlshot.create(helper.getLevel(), crossbowman);
        Vec3 view = crossbowman.getViewVector(1.0F);
        pearl.shoot(view.x, view.y, view.z, 3.15F, 0.0F);
        pearl.setOwner((Entity)null);
        real = land(helper, "crossbow pearl", pearl).point();
        agree(helper, "crossbow pearl", predicted, real);
        onFloor(helper, "crossbow pearl", real, -2);
        helper.succeed();
    }

    /**
     * A golem between the archer and a wall: the marker belongs on the golem, and the real arrow must actually
     * strike and hurt it, or the agreement would be two misses agreeing.
     */
    private static void mob(GameTestHelper helper) {
        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-1, 2, 3), new BlockPos(1, 4, 3), Blocks.STONE);
        IronGolem golem = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(0, 2, 0));
        golem.setNoAi(true);

        Player archer = shooter(helper, new BlockPos(0, 2, -4), 0.0F, 0.0F);
        ItemStack bow = enchanted(helper, Items.BOW, AeEnchantments.LANDMARK);
        Vec3 predicted = LandmarkPrediction.firstImpact(helper.getLevel(), archer, 3.0F, false, false, true);
        if (predicted == null || !golem.getBoundingBox().inflate(0.31).contains(predicted)) {
            helper.fail(Component.literal("Landmark marked " + relative(helper, predicted)
                + " instead of the golem standing in the path"));
        }

        float health = golem.getHealth();
        Arrow arrow = bowArrow(helper, archer, bow, 3.0F);
        Vec3 real = land(helper, "arrow at the golem", arrow).point();
        if (!arrow.isRemoved() || golem.getHealth() >= health) {
            helper.fail(Component.literal("the real arrow never struck the golem, so the comparison proves nothing"));
        }
        agree(helper, "arrow at the golem", predicted, real);
        golem.discard();
        helper.succeed();
    }

    /**
     * An arrow lobbed nearly straight up from just under the build limit, rising past it and falling the height of
     * the world back onto the floor. The draft ended every flight at {@code getMaxY()} and showed nothing here.
     */
    private static void overTheTop(GameTestHelper helper) {
        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-3, -2, -4), new BlockPos(-3, -2, 4), Blocks.STONE);

        Player archer = shooter(helper, new BlockPos(-3, 0, -4), -89.0F, 0.0F);
        archer.setPos(archer.getX(), helper.getLevel().getMaxY() - 10, archer.getZ());
        ItemStack bow = enchanted(helper, Items.BOW, AeEnchantments.LANDMARK);
        Vec3 predicted = LandmarkPrediction.firstImpact(helper.getLevel(), archer, 3.0F, false, false, true);
        Landing landing = land(helper, "lob", bowArrow(helper, archer, bow, 3.0F));
        if (landing.peakY() <= helper.getLevel().getMaxY()) {
            helper.fail(Component.literal("the lob peaked at " + landing.peakY()
                + ", under the build limit, so this proves nothing"));
        }
        agree(helper, "lob", predicted, landing.point());
        onFloor(helper, "lob", landing.point(), -2);
        helper.succeed();
    }

    private record Landing(Vec3 point, double peakY) {}

    /**
     * Ticks a projectile as the server would until it strikes something, and says where.
     *
     * <p>Removal marks both an arrow striking a mob and a pearl landing anywhere, and in both the projectile has
     * already been moved to the point it struck: {@code stepMoveAndHit} sets the arrow's position before the hit,
     * and {@code ThrowableProjectile.tick} sets the pearl's before {@code onHit}. An arrow striking a block is not
     * removed; {@code onHitBlock} zeroes its movement and backs it off {@code 0.05F} along each axis it was
     * travelling on, so that is undone from the movement it had coming into the tick.
     */
    private static Landing land(GameTestHelper helper, String shot, Projectile projectile) {
        double peak = projectile.getY();
        for (int tick = 0; tick < 2 * LandmarkBallistics.MAX_TICKS; tick++) {
            Vec3 incoming = projectile.getDeltaMovement();
            projectile.setOldPosAndRot();
            projectile.tickCount++;
            projectile.tick();
            peak = Math.max(peak, projectile.getY());
            if (projectile.isRemoved()) {
                return new Landing(projectile.position(), peak);
            }
            if (projectile instanceof AbstractArrow && projectile.getDeltaMovement().lengthSqr() == 0.0) {
                return new Landing(projectile.position().add(Math.signum(incoming.x) * 0.05F,
                    Math.signum(incoming.y) * 0.05F, Math.signum(incoming.z) * 0.05F), peak);
            }
        }
        projectile.discard();
        throw helper.assertionException(Component.literal(shot + ": the real projectile never struck anything"));
    }

    private static void agree(GameTestHelper helper, String shot, @Nullable Vec3 predicted, Vec3 real) {
        if (predicted == null) {
            helper.fail(Component.literal(shot + ": Landmark predicted no impact; the real projectile struck "
                + relative(helper, real)));
            return;
        }
        double gap = predicted.distanceTo(real);
        if (gap > TOLERANCE) {
            helper.fail(Component.literal(String.format("%s: Landmark predicted %s, the real projectile struck %s"
                + " (%.3f blocks apart)", shot, relative(helper, predicted), relative(helper, real), gap)));
        }
    }

    /** The landing sits on the top face of the floor built at relative {@code floorY}. */
    private static void onFloor(GameTestHelper helper, String shot, Vec3 real, int floorY) {
        double top = helper.absolutePos(new BlockPos(0, floorY, 0)).getY() + 1.0;
        if (Math.abs(real.y - top) > 1.0E-3) {
            helper.fail(Component.literal(shot + " missed the floor it was aimed at: " + relative(helper, real)));
        }
    }

    /**
     * A mock archer standing at a relative block and looking where it is told.
     *
     * <p>The head yaw is set as well as the body's because the two launch paths read different ones: a bow shoots
     * from {@code getYRot()}, a crossbow from {@code getViewVector}, which reads {@code yHeadRot}. A live player
     * keeps them equal every tick; a mock player is never ticked and starts with a random head yaw, and the first
     * run of this class sent its crossbow bolt five degrees wide, past the wall and fifty blocks into the grass.
     */
    private static Player shooter(GameTestHelper helper, BlockPos standing, float xRot, float yRot) {
        Player shooter = helper.makeMockPlayer(GameType.SURVIVAL);
        Vec3 feet = Vec3.atBottomCenterOf(helper.absolutePos(standing));
        shooter.setPos(feet.x, feet.y, feet.z);
        shooter.setXRot(xRot);
        shooter.setYRot(yRot);
        shooter.setYHeadRot(yRot);
        return shooter;
    }

    private static Player pearlThrower(GameTestHelper helper, float xRot) {
        Player shooter = shooter(helper, new BlockPos(-3, 2, -4), xRot, 0.0F);
        shooter.setShiftKeyDown(true);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 4));
        return shooter;
    }

    /** {@code BowItem.shootProjectile}, spread removed. */
    private static Arrow bowArrow(GameTestHelper helper, Player shooter, ItemStack bow, float speed) {
        Arrow arrow = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), bow);
        arrow.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, speed, 0.0F);
        return arrow;
    }

    /** {@code CrossbowItem.shootProjectile} for the centre arrow, spread removed: the view vector as JOML floats. */
    private static Arrow crossbowArrow(GameTestHelper helper, Player shooter, ItemStack crossbow) {
        Arrow arrow = new Arrow(helper.getLevel(), shooter, new ItemStack(Items.ARROW), crossbow);
        Vector3f shot = shooter.getViewVector(1.0F).toVector3f();
        arrow.shoot(shot.x(), shot.y(), shot.z(), 3.15F, 0.0F);
        return arrow;
    }

    /**
     * Loads every chunk the padded box touches before anything is predicted. The prediction stops where the level
     * has no chunk, as a client past its view distance must; a padding chunk still loading in fresh terrain would
     * make that a coin flip on this run's random position.
     */
    private static void loadPaddedChunks(GameTestHelper helper) {
        for (int x = -4; x <= 4; x += 8) {
            for (int z = -4; z <= 4; z += 8) {
                helper.getLevel().getChunkAt(helper.absolutePos(new BlockPos(x, 0, z)));
            }
        }
    }

    private static void fill(GameTestHelper helper, BlockPos from, BlockPos to, Block block) {
        for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
            helper.setBlock(pos, block);
        }
    }

    @SafeVarargs
    private static ItemStack enchanted(GameTestHelper helper, Item item, ResourceKey<Enchantment>... keys) {
        ItemStack stack = new ItemStack(item);
        for (ResourceKey<Enchantment> key : keys) {
            stack.enchant(enchantment(helper, key), 1);
        }
        return stack;
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }

    private static String relative(GameTestHelper helper, @Nullable Vec3 absolute) {
        if (absolute == null) {
            return "nothing";
        }
        Vec3 local = helper.relativeVec(absolute);
        return String.format("(%.3f, %.3f, %.3f)", local.x, local.y, local.z);
    }
}
