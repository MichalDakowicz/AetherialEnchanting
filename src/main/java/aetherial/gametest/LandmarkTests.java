package aetherial.gametest;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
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
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePearlshot;
import aetherial.enchant.LandmarkBallistics;
import aetherial.enchant.LandmarkBallistics.Kind;
import aetherial.enchant.LandmarkPath;
import aetherial.enchant.LandmarkPrediction;
import aetherial.enchant.LandmarkPrediction.Launch;
import aetherial.enchant.LandmarkPrediction.Shot;
import aetherial.enchant.LandmarkPrediction.Trajectory;
import aetherial.enchant.LandmarkVolley;
import aetherial.mixin.ProjectileWeaponShootInvoker;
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
 *
 * <p><b>The whole path is held to the real flight, not only the landing</b>, because the preview draws it: every
 * case compares the predicted path point by point with where the real projectile stood at launch and after each
 * tick. The same comparison in every case rather than a case of its own, so the path is checked through water, as a
 * pearl, into a mob and over the build limit as well as through air — each a different way for a line to drift from
 * the flight while the two still end in the same place.
 */
public final class LandmarkTests {
    /**
     * How far apart the predicted and real impacts may be. Both follow the same arithmetic, crossbow launches through
     * the game's own JOML floats included, and in every case here they agree to the last bit; the allowance only keeps
     * a rounding difference nobody has found yet from reading as a wrong flight. The draft's water order missed by two
     * blocks; a Multishot side arrow turned about the world's vertical instead of the shooter's up vector misses by
     * several hundredths at the range the volley cases shoot.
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
        AeGameTest.register(event, "landmark_multishot_crossbow_arrows_land_where_real_ones_do",
            helper -> multishotCrossbow(helper, false));
        AeGameTest.register(event, "landmark_pearlshot_multishot_crossbow_previews_every_projectile",
            helper -> multishotCrossbow(helper, true));
        AeGameTest.register(event, "landmark_multishot_bow_arrows_land_where_real_ones_do", LandmarkTests::multishotBow);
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
        Trajectory predicted = predict(helper, archer, Launch.BOW, Kind.ARROW, 3.0F);
        Landing real = land(helper, "full-draw bow", bowArrow(helper, archer, bow, 3.0F));
        agree(helper, "full-draw bow", predicted, real);
        onFloor(helper, "full-draw bow", real.point(), -2);
        if (predicted != null && predicted.hitsEntity()) {
            helper.fail(Component.literal("a shot into the floor is marked as hitting an entity, so it would draw red"));
        }

        Player crossbowman = shooter(helper, new BlockPos(-3, 2, -4), 0.0F, 0.0F);
        ItemStack crossbow = enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK);
        predicted = predict(helper, crossbowman, Launch.CROSSBOW, Kind.ARROW, 3.15F);
        real = land(helper, "crossbow", crossbowArrow(helper, crossbowman, crossbow));
        agree(helper, "crossbow", predicted, real);
        if (Math.abs(real.point().z - helper.absolutePos(new BlockPos(-3, 2, 4)).getZ()) > 1.0E-3) {
            helper.fail(Component.literal("the crossbow arrow missed the wall it was aimed at: " + relative(helper,
                real.point())));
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
            Trajectory predicted = predict(helper, archer, Launch.BOW,
                bubblestream ? Kind.BUBBLESTREAM_ARROW : Kind.ARROW, speed);

            Arrow arrow = bowArrow(helper, archer, bow, speed);
            // The spawn hook is where Bubblestream marks an arrow; without it this case would fly a plain arrow
            // and compare it against a Bubblestream prediction.
            arrow.applyOnProjectileSpawned(helper.getLevel(), new ItemStack(Items.ARROW));
            if (arrow.getData(AeAttachments.BUBBLESTREAM_ARROW.get()) != bubblestream) {
                helper.fail(Component.literal(shot + ": the real arrow's Bubblestream mark is wrong"));
            }
            Landing real = land(helper, shot, arrow);
            agree(helper, shot, predicted, real);
            onFloor(helper, shot, real.point(), -4);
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
        Trajectory predicted = predict(helper, archer, Launch.BOW, Kind.PEARL, speed);
        ThrownEnderpearl pearl = AePearlshot.create(helper.getLevel(), archer);
        pearl.shootFromRotation(archer, archer.getXRot(), archer.getYRot(), 0.0F, speed, 0.0F);
        pearl.setOwner((Entity)null);
        Landing real = land(helper, "bow pearl", pearl);
        agree(helper, "bow pearl", predicted, real);
        onFloor(helper, "bow pearl", real.point(), -2);

        Player crossbowman = pearlThrower(helper, -89.0F);
        ItemStack crossbow = enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK, AeEnchantments.PEARLSHOT);
        crossbowman.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        predicted = predict(helper, crossbowman, Launch.CROSSBOW_PEARL, Kind.PEARL, 3.15F);
        pearl = AePearlshot.create(helper.getLevel(), crossbowman);
        Vec3 view = crossbowman.getViewVector(1.0F);
        pearl.shoot(view.x, view.y, view.z, 3.15F, 0.0F);
        pearl.setOwner((Entity)null);
        real = land(helper, "crossbow pearl", pearl);
        agree(helper, "crossbow pearl", predicted, real);
        onFloor(helper, "crossbow pearl", real.point(), -2);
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
        Trajectory predicted = predict(helper, archer, Launch.BOW, Kind.ARROW, 3.0F);
        if (predicted == null || !golem.getBoundingBox().inflate(0.31).contains(predicted.impact())) {
            helper.fail(Component.literal("Landmark marked " + relative(helper,
                predicted == null ? null : predicted.impact()) + " instead of the golem standing in the path"));
        }
        if (predicted != null && !predicted.hitsEntity()) {
            helper.fail(Component.literal("a shot on the golem is not marked as hitting an entity, so it would not"
                + " draw red"));
        }

        float health = golem.getHealth();
        Arrow arrow = bowArrow(helper, archer, bow, 3.0F);
        Landing real = land(helper, "arrow at the golem", arrow);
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
        Trajectory predicted = predict(helper, archer, Launch.BOW, Kind.ARROW, 3.0F);
        Landing landing = land(helper, "lob", bowArrow(helper, archer, bow, 3.0F));
        if (landing.peakY() <= helper.getLevel().getMaxY()) {
            helper.fail(Component.literal("the lob peaked at " + landing.peakY()
                + ", under the build limit, so this proves nothing"));
        }
        agree(helper, "lob", predicted, landing);
        onFloor(helper, "lob", landing.point(), -2);
        helper.succeed();
    }

    /**
     * A charged Multishot crossbow aimed 25 degrees up, fired for real through {@code performShooting} with the
     * spread taken out, every projectile of the volley held to the path {@link LandmarkVolley} and
     * {@link LandmarkPrediction} give it — with Pearlshot, the pearl beside the three arrows as well.
     *
     * <p><b>Aimed up on purpose.</b> Aimed level, turning the view about the shooter's up vector and turning the yaw
     * are the same turn, so a preview that fanned its side arrows the wrong way would still pass. Tilted, the up
     * vector tilts with the view and the two part: the side arrows fly lower and wider than a turn of the yaw puts
     * them, which is the approximation ProjectilesTrajectoryPreview makes.
     *
     * <p><b>Shot from the structure's own column</b>, relative x = z = 0, because the real projectiles are spawned
     * into the level by the game's own loop and have to be found again with an entity query, which only the forced
     * chunk answers for sure (API notes, "An entity query silently skips chunks that are not accessible"). The volley
     * leaves from eye height, above the barrier ring round the column's foot.
     */
    private static void multishotCrossbow(GameTestHelper helper, boolean pearl) {
        String shot = pearl ? "Pearlshot Multishot volley" : "Multishot volley";
        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-4, 2, VOLLEY_WALL_Z), new BlockPos(4, 9, VOLLEY_WALL_Z), Blocks.STONE);

        Player crossbowman = shooter(helper, new BlockPos(0, 2, 0), -25.0F, 0.0F);
        ItemStack crossbow = pearl
            ? enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK, Enchantments.MULTISHOT,
                AeEnchantments.PEARLSHOT)
            : enchanted(helper, Items.CROSSBOW, AeEnchantments.LANDMARK, Enchantments.MULTISHOT);
        crossbow.set(DataComponents.CHARGED_PROJECTILES, ChargedProjectiles.ofNonEmpty(List.of(
            new ItemStack(Items.ARROW), new ItemStack(Items.ARROW), new ItemStack(Items.ARROW))));
        crossbowman.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        if (pearl) {
            crossbowman.setShiftKeyDown(true);
            crossbowman.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 4));
        }

        List<Predicted> predicted = predictAll(helper, shot, crossbowman,
            LandmarkVolley.crossbow(crossbowman, crossbow), pearl ? 4 : 3);
        List<Projectile> real = fire(helper, shot, crossbowman, pearl ? 4 : 3, () ->
            ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), crossbowman,
                InteractionHand.MAIN_HAND, crossbow, 3.15F, 0.0F, null));
        compareVolley(helper, shot, predicted, real);
        helper.succeed();
    }

    /**
     * A bow carrying Multishot, which vanilla fans by turning the <i>yaw</i>, every arrow keeping the shooter's
     * pitch. Aimed up for the same reason as the crossbow case. Fired through vanilla's own volley loop with no spread
     * ({@link ProjectileWeaponShootInvoker}), because the bow's release hard-codes one.
     */
    private static void multishotBow(GameTestHelper helper) {
        String shot = "Multishot bow volley";
        loadPaddedChunks(helper);
        fill(helper, new BlockPos(-4, 2, VOLLEY_WALL_Z), new BlockPos(4, 9, VOLLEY_WALL_Z), Blocks.STONE);

        Player archer = shooter(helper, new BlockPos(0, 2, 0), -25.0F, 0.0F);
        ItemStack bow = enchanted(helper, Items.BOW, AeEnchantments.LANDMARK, Enchantments.MULTISHOT);
        archer.setItemInHand(InteractionHand.MAIN_HAND, bow);

        List<Predicted> predicted = predictAll(helper, shot, archer, LandmarkVolley.bow(archer, bow, 3.0F), 3);
        List<ItemStack> ammo = List.of(new ItemStack(Items.ARROW), new ItemStack(Items.ARROW),
            new ItemStack(Items.ARROW));
        List<Projectile> real = fire(helper, shot, archer, 3, () ->
            ((ProjectileWeaponShootInvoker)(Object)Items.BOW).aetherial$shoot(helper.getLevel(), archer,
                InteractionHand.MAIN_HAND, bow, ammo, 3.0F, 0.0F, true, null));
        compareVolley(helper, shot, predicted, real);
        helper.succeed();
    }

    /** The wall the volley cases shoot at, a few blocks ahead of the column so the side arrows stay inside the box. */
    private static final int VOLLEY_WALL_Z = 4;

    /** One projectile of a previewed volley: how it was launched, and where the prediction flew it. */
    private record Predicted(Shot shot, Trajectory flight) {}

    private static List<Predicted> predictAll(GameTestHelper helper, String shot, Player shooter, List<Shot> volley,
                                              int expected) {
        if (volley.size() != expected) {
            throw helper.assertionException(Component.literal(String.format("%s: Landmark previews %d projectiles,"
                + " the weapon fires %d", shot, volley.size(), expected)));
        }
        List<Predicted> predicted = new ArrayList<>();
        for (Shot each : volley) {
            Trajectory flight = LandmarkPrediction.predict(helper.getLevel(), shooter, each);
            if (flight == null) {
                throw helper.assertionException(Component.literal(shot + ": Landmark found no impact for " + each));
            }
            predicted.add(new Predicted(each, flight));
        }
        return predicted;
    }

    /**
     * Fires a real volley and hands back the projectiles it spawned, still unticked. Pearls lose their owner so their
     * landing only discards them, as in {@link #pearls}.
     */
    private static List<Projectile> fire(GameTestHelper helper, String shot, Player shooter, int expected,
                                         Runnable volley) {
        Vec3 muzzle = new Vec3(shooter.getX(), shooter.getEyeY() - 0.1F, shooter.getZ());
        volley.run();
        List<Projectile> real = helper.getLevel().getEntitiesOfClass(Projectile.class, AABB.ofSize(muzzle, 1, 1, 1));
        if (real.size() != expected) {
            real.forEach(Entity::discard);
            throw helper.assertionException(Component.literal(String.format("%s: the weapon spawned %d projectiles,"
                + " %d expected", shot, real.size(), expected)));
        }
        for (Projectile projectile : real) {
            if (projectile instanceof ThrownEnderpearl thrown) {
                thrown.setOwner((Entity)null);
            }
        }
        return real;
    }

    /**
     * Pairs each real projectile with a prediction of the same kind, then holds each pair to {@link #agree}, and
     * requires every landing on the wall the volley was aimed at, so that two misses cannot agree.
     *
     * <p>Paired by the direction it was launched in, because the query hands the spawned projectiles back in no order
     * the volley promises. An arrow is paired with the arrow prediction whose first step points most nearly its way —
     * for an arrow, the first step is its launch velocity exactly — which a preview fanning the wrong way still pairs
     * correctly, a fraction of a degree off, so such a preview then fails on its points rather than on the pairing.
     * There is at most one pearl, so it pairs by kind alone.
     */
    private static void compareVolley(GameTestHelper helper, String shot, List<Predicted> predicted,
                                      List<Projectile> real) {
        List<Predicted> unpaired = new ArrayList<>(predicted);
        try {
            for (Projectile projectile : real) {
                boolean pearl = projectile instanceof ThrownEnderpearl;
                Vec3 direction = projectile.getDeltaMovement().normalize();
                Predicted match = unpaired.stream()
                    .filter(each -> (each.shot().kind() == Kind.PEARL) == pearl)
                    .max(Comparator.comparingDouble(each -> firstStep(each.flight()).normalize().dot(direction)))
                    .orElseThrow(() -> helper.assertionException(Component.literal(shot
                        + ": no prediction left for a real " + (pearl ? "pearl" : "arrow"))));
                unpaired.remove(match);
                String which = pearl ? shot + " pearl" : String.format("%s arrow at %.1f degrees", shot,
                    match.shot().angle());
                Landing landing = land(helper, which, projectile);
                agree(helper, which, match.flight(), landing);
                double wall = helper.absolutePos(new BlockPos(0, 0, VOLLEY_WALL_Z)).getZ();
                if (Math.abs(landing.point().z - wall) > 1.0E-3) {
                    helper.fail(Component.literal(which + " missed the wall it was aimed at: "
                        + relative(helper, landing.point())));
                }
            }
        } finally {
            real.forEach(Entity::discard);
        }
    }

    private static Vec3 firstStep(Trajectory flight) {
        LandmarkPath path = flight.path();
        return new Vec3(path.x(1) - path.x(0), path.y(1) - path.y(0), path.z(1) - path.z(0));
    }

    /** One projectile launched straight, as the single-shot cases fire it. */
    private static @Nullable Trajectory predict(GameTestHelper helper, Player shooter, Launch launch, Kind kind,
                                                float speed) {
        return LandmarkPrediction.predict(helper.getLevel(), shooter, new Shot(launch, kind, speed, 0.0F));
    }

    /**
     * Where a real projectile struck, how high it rose, and every position it held on the way: its spawn point,
     * where it stood after each tick it flew clear, and last the point it struck.
     */
    private record Landing(Vec3 point, double peakY, List<Vec3> path) {}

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
        List<Vec3> path = new ArrayList<>();
        path.add(projectile.position());
        for (int tick = 0; tick < 2 * LandmarkBallistics.MAX_TICKS; tick++) {
            Vec3 incoming = projectile.getDeltaMovement();
            projectile.setOldPosAndRot();
            projectile.tickCount++;
            projectile.tick();
            peak = Math.max(peak, projectile.getY());
            if (projectile.isRemoved()) {
                return landed(projectile.position(), peak, path);
            }
            if (projectile instanceof AbstractArrow && projectile.getDeltaMovement().lengthSqr() == 0.0) {
                return landed(projectile.position().add(Math.signum(incoming.x) * 0.05F,
                    Math.signum(incoming.y) * 0.05F, Math.signum(incoming.z) * 0.05F), peak, path);
            }
            path.add(projectile.position());
        }
        projectile.discard();
        throw helper.assertionException(Component.literal(shot + ": the real projectile never struck anything"));
    }

    private static Landing landed(Vec3 point, double peak, List<Vec3> path) {
        path.add(point);
        return new Landing(point, peak, path);
    }

    /**
     * The prediction agrees with the real flight: the same landing within {@link #TOLERANCE}, and the same path —
     * as many points, each within the tolerance of the real projectile's position at that tick, ending on the
     * predicted impact itself.
     *
     * <p>The count is checked before the points because a path that skipped or repeated a tick would otherwise be
     * compared out of step, and the failure would name some later tick instead of the missing one. The last point is
     * required to <i>be</i> the impact, exactly rather than within the tolerance, because the marker is drawn at the
     * impact and the line is meant to end inside it: an end nudged by less than the tolerance would pass every other
     * check here.
     */
    private static void agree(GameTestHelper helper, String shot, @Nullable Trajectory predicted, Landing real) {
        if (predicted == null) {
            helper.fail(Component.literal(shot + ": Landmark predicted no impact; the real projectile struck "
                + relative(helper, real.point())));
            return;
        }
        double gap = predicted.impact().distanceTo(real.point());
        if (gap > TOLERANCE) {
            helper.fail(Component.literal(String.format("%s: Landmark predicted %s, the real projectile struck %s"
                + " (%.3f blocks apart)", shot, relative(helper, predicted.impact()), relative(helper, real.point()),
                gap)));
        }

        LandmarkPath path = predicted.path();
        if (path.size() != real.path().size()) {
            helper.fail(Component.literal(String.format("%s: Landmark's path has %d points, the real flight %d",
                shot, path.size(), real.path().size())));
        }
        for (int i = 0; i < path.size(); i++) {
            Vec3 point = new Vec3(path.x(i), path.y(i), path.z(i));
            double apart = point.distanceTo(real.path().get(i));
            if (apart > TOLERANCE) {
                helper.fail(Component.literal(String.format("%s: at tick %d Landmark's path is at %s, the real"
                    + " projectile at %s (%.3f blocks apart)", shot, i, relative(helper, point),
                    relative(helper, real.path().get(i)), apart)));
            }
        }
        int last = path.size() - 1;
        if (path.x(last) != predicted.impact().x || path.y(last) != predicted.impact().y
                || path.z(last) != predicted.impact().z) {
            helper.fail(Component.literal(shot + ": Landmark's path ends at " + relative(helper,
                new Vec3(path.x(last), path.y(last), path.z(last))) + ", not at its own impact "
                + relative(helper, predicted.impact())));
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
