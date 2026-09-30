package aetherial.gametest;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.SuspendRules;

/**
 * Suspend through a mock player ticked whole, one {@code Player.tick()} per game tick.
 *
 * <p><b>Whole ticks rather than bare {@code travel} calls</b>, which is where these differ from
 * {@code ClimberTests}. Suspend depends on the order inside a tick — the draw counter advances in
 * {@code updatingUsingItem} before {@code aiStep} travels, the fluid flag is refreshed in {@code baseTick} before
 * that, and the grace has to see the tick a draw ends on. A bare {@code travel} call would skip all three and could
 * pass with the order wrong.
 *
 * <p><b>Every draw happens on a platform</b>, grounded, and the drop starts when the platform is removed. So a case
 * begins its fall from rest with the draw already where it wants it, and nothing can suspend or arm the grace
 * before the drop. The first tick after the platform goes still starts on the ground (the flag is only updated by
 * the move), so Suspend is off for it: it moves 0.078 and leaves vanilla's -0.155 behind, and the cap takes hold
 * on the second. A case that asserts the cap therefore starts measuring there.
 *
 * <p>The mock is never added to the level, so no entity query is involved and the column's position within its
 * chunk does not matter; everything still stands on relative x = z = 0, above the barrier ring, out of habit.
 */
public final class SuspendTests {
    private static final BlockPos PLATFORM = new BlockPos(0, 40, 0);

    /** Ten blocks below where the archer stands: past the three-block safe fall, so the landing hurts. */
    private static final BlockPos FLOOR = new BlockPos(0, 30, 0);

    private static final double CAP = SuspendRules.FALL_CAP;
    private static final double EPSILON = 1.0E-6;

    /**
     * Comfortably past the cap. Vanilla's own velocity after one capped tick lifts is -0.2009, and this keeps
     * "falls normally again" from passing on a rounding error.
     */
    private static final double CLEARLY_FASTER = CAP + 0.05;

    private SuspendTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "suspend_full_draw_caps_fall", SuspendTests::fullDraw);
        AeGameTest.register(event, "suspend_level_one_ignores_half_draw", SuspendTests::levelOneHalfDraw);
        AeGameTest.register(event, "suspend_level_two_caps_from_half_draw", SuspendTests::levelTwoHalfDraw);
        AeGameTest.register(event, "suspend_level_two_grace_after_the_draw_ends", SuspendTests::grace);
        AeGameTest.register(event, "suspend_slow_fall_still_deals_fall_damage", SuspendTests::fallDamage);
        AeGameTest.register(event, "suspend_level_two_air_control", SuspendTests::airControl);
        AeGameTest.register(event, "suspend_idle_gliding_in_water_and_on_crossbows", SuspendTests::exclusions);
    }

    /** (a) Level I at full draw holds the cap where vanilla gravity outruns it; upward motion is left alone. */
    private static void fullDraw(GameTestHelper helper) {
        Holder<Enchantment> suspend = suspend(helper);
        if (suspend.value().getMaxLevel() != SuspendRules.MAX_LEVEL
                || !new ItemStack(Items.BOW).supportsEnchantment(suspend)
                || new ItemStack(Items.CROSSBOW).supportsEnchantment(suspend)) {
            helper.fail("Suspend must have two levels on bows and none on crossbows");
        }
        if (suspend.is(EnchantmentTags.IN_ENCHANTING_TABLE) || suspend.is(EnchantmentTags.ON_RANDOM_LOOT)
                || suspend.is(EnchantmentTags.TRADEABLE)) {
            helper.fail("Suspend must come from the altar alone");
        }
        if (AeCeilings.declaredFor(helper.getLevel().registryAccess(), suspend).isPresent()
                || AeBacklash.declaredFor(helper.getLevel().registryAccess(), suspend).isPresent()) {
            helper.fail("Suspend must declare neither an over-cap ceiling nor a backlash");
        }

        Player plain = drawn(helper, bow(helper, 0), 20);
        drop(helper);
        double fastest = fastest(fall(plain, 12));
        if (fastest < CLEARLY_FASTER) {
            helper.fail("an unenchanted drop never outran the cap, so this case proves nothing: " + fastest);
        }

        Player archer = drawn(helper, bow(helper, 1), 20);
        drop(helper);
        tick(archer);
        List<Step> capped = fall(archer, 12);
        assertCapped(helper, "Suspend I at full draw", capped);
        if (Math.abs(capped.getLast().descent() - CAP) > EPSILON) {
            helper.fail("Suspend I was slower than the cap rather than at it: " + capped.getLast().descent());
        }

        // A cap on speed in both directions would pass everything above and still be wrong: jumping, knockback
        // and a launch upward are none of its business.
        plain.setDeltaMovement(0.0, 0.42, 0.0);
        archer.setDeltaMovement(0.0, 0.42, 0.0);
        Step plainRise = tick(plain);
        Step archerRise = tick(archer);
        if (Math.abs(plainRise.descent() - archerRise.descent()) > EPSILON
                || Math.abs(plainRise.velocity() - archerRise.velocity()) > EPSILON) {
            helper.fail("Suspend changed an upward launch: " + archerRise + " against " + plainRise);
        }
        helper.succeed();
    }

    /** (b) Level I's gate is the full draw: from ten ticks to nineteen it falls exactly as vanilla does. */
    private static void levelOneHalfDraw(GameTestHelper helper) {
        Player plain = drawn(helper, bow(helper, 0), 10);
        drop(helper);
        List<Step> vanilla = fall(plain, 9);

        Player archer = drawn(helper, bow(helper, 1), 10);
        drop(helper);
        List<Step> halfDrawn = fall(archer, 9);

        if (archer.getTicksUsingItem() != 19) {
            helper.fail("the half-draw window ran to " + archer.getTicksUsingItem() + " ticks, not nineteen");
        }
        if (fastest(vanilla) < CLEARLY_FASTER) {
            helper.fail("the half-draw window never outran the cap, so this case proves nothing");
        }
        assertSame(helper, "Suspend I at half draw", vanilla, halfDrawn);
        helper.succeed();
    }

    /** (c) Level II caps from half draw — the same window level I ignores. */
    private static void levelTwoHalfDraw(GameTestHelper helper) {
        Player archer = drawn(helper, bow(helper, 2), 10);
        drop(helper);
        tick(archer);
        List<Step> halfDrawn = fall(archer, 8);
        if (archer.getTicksUsingItem() != 19) {
            helper.fail("the half-draw window ran to " + archer.getTicksUsingItem() + " ticks, not nineteen");
        }
        assertCapped(helper, "Suspend II at half draw", halfDrawn);
        if (Math.abs(halfDrawn.getLast().descent() - CAP) > EPSILON) {
            helper.fail("Suspend II at half draw was not at the cap: " + halfDrawn.getLast().descent());
        }
        helper.succeed();
    }

    /**
     * (d) Level II lingers for exactly twenty ticks after a release or a swap, level I not at all, and landing ends
     * the grace for good.
     *
     * <p>The grace is pinned by the stored velocity rather than the distance moved: while capped, the velocity is
     * held at the cap, and the first free tick leaves vanilla's -0.2009 behind it. The distance cannot tell a
     * twenty-tick grace from a nineteen-tick one, because the first free tick still moves by the capped velocity
     * it inherited.
     */
    private static void grace(GameTestHelper helper) {
        Player released = suspendedFor(helper, 2, 5);
        released.releaseUsingItem();
        if (released.isUsingItem()) {
            helper.fail("releasing the bow left the mock still drawing");
        }
        assertGrace(helper, "released Suspend II", released);

        Player swapped = suspendedFor(helper, 2, 5);
        swapped.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        assertGrace(helper, "Suspend II swapped away", swapped);
        if (swapped.isUsingItem()) {
            helper.fail("swapping the bow away left the mock still drawing");
        }

        Player levelOne = suspendedFor(helper, 1, 5);
        levelOne.releaseUsingItem();
        Step first = tick(levelOne);
        if (first.velocity() > -CLEARLY_FASTER) {
            helper.fail("released Suspend I kept a grace: velocity " + first.velocity());
        }

        // Released high enough for the grace to have most of its second left on landing. If landing only paused
        // it, stepping off the block afterwards would be capped again.
        Player lander = suspendedFor(helper, 2, 3);
        lander.releaseUsingItem();
        assertCapped(helper, "the first grace tick before landing", List.of(tick(lander)));
        ServerLevel level = helper.getLevel();
        BlockPos under = lander.blockPosition().below();
        level.setBlockAndUpdate(under, Blocks.STONE.defaultBlockState());
        int landing = 0;
        while (!lander.onGround() && landing < 12) {
            tick(lander);
            landing++;
        }
        if (!lander.onGround()) {
            helper.fail("the graced archer never landed on the block placed under it");
        }
        level.setBlockAndUpdate(under, Blocks.AIR.defaultBlockState());
        tick(lander);
        Step offTheEdge = tick(lander);
        if (offTheEdge.velocity() > -CAP - EPSILON) {
            helper.fail("the grace survived landing " + landing + " ticks in: velocity " + offTheEdge.velocity());
        }
        helper.succeed();
    }

    /**
     * (e) Slow fall only: the capped drop still counts in full, and deals the damage the same drop does at vanilla
     * speed. Vanilla's Slow Falling effect would have taken the damage away by resetting the fall distance.
     */
    private static void fallDamage(GameTestHelper helper) {
        helper.setBlock(FLOOR, Blocks.STONE);

        Player plain = drawn(helper, bow(helper, 0), 20);
        drop(helper);
        int plainTicks = land(helper, plain, 60, false);
        float plainDamage = plain.getMaxHealth() - plain.getHealth();
        if (plainDamage <= 0.0F) {
            helper.fail("a ten-block drop dealt no damage, so this case proves nothing");
        }

        Player archer = drawn(helper, bow(helper, 1), 20);
        drop(helper);
        int ticks = land(helper, archer, 200, true);
        float damage = archer.getMaxHealth() - archer.getHealth();
        if (ticks < plainTicks * 3) {
            helper.fail("Suspend did not slow the drop: " + ticks + " ticks against " + plainTicks);
        }
        if (Math.abs(damage - plainDamage) > 0.001F) {
            helper.fail("the slow ten-block drop dealt " + damage + " where the same drop at full speed dealt "
                + plainDamage);
        }
        helper.succeed();
    }

    /**
     * (f) Level II's full draw gives half as much air acceleration again for the same input; level I, level II at
     * half draw and level II's grace give none.
     *
     * <p>The bow's input cut does not appear here: it is applied to the keys in {@code LocalPlayer.modifyInput},
     * client-side, and a mock player's input goes to {@code travel} unscaled. What this pins is the part Suspend
     * owns, the multiplier on the air speed, which the cut then multiplies in a real client.
     */
    private static void airControl(GameTestHelper helper) {
        double plain = airAcceleration(helper, drawn(helper, bow(helper, 0), 20), false);
        double levelOne = airAcceleration(helper, drawn(helper, bow(helper, 1), 20), false);
        double levelTwo = airAcceleration(helper, drawn(helper, bow(helper, 2), 20), false);
        double halfDraw = airAcceleration(helper, drawn(helper, bow(helper, 2), 12), false);
        double graced = airAcceleration(helper, drawn(helper, bow(helper, 2), 20), true);

        if (plain <= 0.0) {
            helper.fail("forward input moved nobody through the air, so this case proves nothing");
        }
        assertRatio(helper, "Suspend II at full draw", SuspendRules.AIR_CONTROL_MULTIPLIER, levelTwo / plain);
        assertRatio(helper, "Suspend I at full draw", 1.0, levelOne / plain);
        assertRatio(helper, "Suspend II at half draw", 1.0, halfDraw / plain);
        assertRatio(helper, "Suspend II's grace", 1.0, graced / plain);
        helper.succeed();
    }

    /**
     * (g) Nothing while gliding or in water, and nothing on a crossbow: each falls exactly as the same setup does
     * without the enchantment, from a speed the cap would have cut.
     */
    private static void exclusions(GameTestHelper helper) {
        Step plainGlide = glide(helper, 0);
        Step glide = glide(helper, 2);
        if (plainGlide.descent() < CLEARLY_FASTER) {
            helper.fail("the glide never outran the cap, so its case proves nothing: " + plainGlide);
        }
        assertSame(helper, "Suspend II while gliding", List.of(plainGlide), List.of(glide));

        Step plainSwim = swim(helper, 0);
        Step swim = swim(helper, 2);
        if (plainSwim.descent() < CLEARLY_FASTER) {
            helper.fail("the plunge never outran the cap, so its case proves nothing: " + plainSwim);
        }
        assertSame(helper, "Suspend II in water", List.of(plainSwim), List.of(swim));

        // A crossbow's use ticks are its charge. One given Suspend by command must not slow the fall while it loads.
        Player plainLoader = drawn(helper, weapon(helper, Items.CROSSBOW, 0), 20);
        drop(helper);
        List<Step> vanilla = fall(plainLoader, 5);
        Player loader = drawn(helper, weapon(helper, Items.CROSSBOW, 2), 20);
        drop(helper);
        List<Step> charging = fall(loader, 5);
        if (fastest(vanilla) < CLEARLY_FASTER) {
            helper.fail("the crossbow drop never outran the cap, so its case proves nothing");
        }
        assertSame(helper, "a charging Suspend II crossbow", vanilla, charging);
        helper.succeed();
    }

    // --- setups -----------------------------------------------------------------------------------------------

    /** A survival mock settled on the platform and drawing {@code weapon}, grounded, for {@code drawTicks}. */
    private static Player drawn(GameTestHelper helper, ItemStack weapon, int drawTicks) {
        return draw(helper, standing(helper, weapon), drawTicks);
    }

    private static Player standing(GameTestHelper helper, ItemStack weapon) {
        helper.setBlock(PLATFORM, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos top = helper.absolutePos(PLATFORM.above());
        player.setPos(top.getX() + 0.5, top.getY(), top.getZ() + 0.5);
        player.setDeltaMovement(Vec3.ZERO);
        player.setYRot(0.0F);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
        // A fresh entity is not on the ground until a move has collided downward; two ticks settle it.
        player.tick();
        player.tick();
        if (!player.onGround()) {
            helper.fail("the mock never settled on the platform");
        }
        return player;
    }

    private static Player draw(GameTestHelper helper, Player player, int drawTicks) {
        player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int i = 0; i < drawTicks; i++) {
            player.tick();
        }
        if (!player.onGround() || player.getTicksUsingItem() != drawTicks) {
            helper.fail("the draw did not reach " + drawTicks + " grounded ticks: " + player.getTicksUsingItem());
        }
        return player;
    }

    /** A level {@code level} archer at full draw, dropped and capped for {@code ticks} airborne ticks. */
    private static Player suspendedFor(GameTestHelper helper, int level, int ticks) {
        Player archer = drawn(helper, bow(helper, level), 20);
        drop(helper);
        tick(archer);
        assertCapped(helper, "Suspend " + level + " before the draw ends", fall(archer, ticks));
        return archer;
    }

    private static void drop(GameTestHelper helper) {
        helper.setBlock(PLATFORM, Blocks.AIR);
    }

    /** Twenty capped ticks at the cap's velocity, then a free one at vanilla's. */
    private static void assertGrace(GameTestHelper helper, String caseName, Player player) {
        for (int tick = 1; tick <= SuspendRules.GRACE_TICKS; tick++) {
            Step step = tick(player);
            if (step.descent() > CAP + EPSILON || Math.abs(step.velocity() + CAP) > EPSILON) {
                helper.fail(caseName + " lost the cap " + tick + " ticks into the grace: " + step);
            }
        }
        Step after = tick(player);
        if (after.velocity() > -CLEARLY_FASTER) {
            helper.fail(caseName + " was still capped after " + SuspendRules.GRACE_TICKS + " ticks: " + after);
        }
    }

    /** Ticks until landed on the floor; the ticks it took. With {@code capped}, every tick is held to the cap. */
    private static int land(GameTestHelper helper, Player player, int limit, boolean capped) {
        for (int tick = 1; tick <= limit; tick++) {
            Step step = tick(player);
            if (capped && step.descent() > CAP + EPSILON) {
                helper.fail("Suspend I at full draw fell " + step.descent() + " on tick " + tick + " of the drop");
            }
            if (player.onGround()) {
                return tick;
            }
        }
        helper.fail("the drop never reached the floor within " + limit + " ticks");
        return limit;
    }

    /**
     * Horizontal distance gained in one airborne tick of full forward input from a standstill, which is the
     * acceleration {@code moveRelative} adds. With {@code releaseFirst}, measured on a grace tick instead.
     *
     * <p>The grace case releases only after one <b>suspending</b> airborne tick, and checks the velocity is held at
     * the cap on both ticks after. Its first version released straight after the drop's grounded tick, so Suspend
     * was not active when the draw ended, no grace started, and the case measured an ordinary tick: it passed with
     * air control granted during the grace, and only falsifying it showed that.
     */
    private static double airAcceleration(GameTestHelper helper, Player player, boolean releaseFirst) {
        drop(helper);
        tick(player);
        if (releaseFirst) {
            tick(player);
            player.releaseUsingItem();
            tick(player);
            assertHeldAtCap(helper, "the grace before the push", player.getDeltaMovement().y);
        }
        if (player.onGround() || player.getDeltaMovement().horizontalDistance() > EPSILON) {
            helper.fail("the air-control archer was not airborne and still before its push");
        }
        player.zza = 1.0F;
        Step push = tick(player);
        player.zza = 0.0F;
        if (releaseFirst) {
            assertHeldAtCap(helper, "the grace during the push", push.velocity());
        }
        return push.horizontal();
    }

    private static void assertHeldAtCap(GameTestHelper helper, String caseName, double velocity) {
        if (Math.abs(velocity + CAP) > EPSILON) {
            helper.fail(caseName + " was not capped, so the case measured no grace: velocity " + velocity);
        }
    }

    /** One tick of elytra flight from a fast descent, after one ordinary airborne tick off the platform. */
    private static Step glide(GameTestHelper helper, int level) {
        Player player = standing(helper, bow(helper, level));
        // Worn before the draw's ticks so the gliding-flight attribute is in place before the glide is asked for.
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.ELYTRA));
        draw(helper, player, 20);
        drop(helper);
        // Off the ground first, so gliding is the only thing left that could be switching Suspend off.
        tick(player);
        player.startFallFlying();
        player.setDeltaMovement(0.0, -0.5, 0.0);
        Step step = tick(player);
        if (!player.isFallFlying()) {
            helper.fail("the mock stopped gliding, so the glide case measured ordinary air");
        }
        return step;
    }

    /** One tick in still water from a fast descent, after one ordinary airborne tick off the platform. */
    private static Step swim(GameTestHelper helper, int level) {
        Player player = drawn(helper, bow(helper, level), 20);
        drop(helper);
        tick(player);
        ServerLevel world = helper.getLevel();
        BlockPos feet = player.blockPosition();
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int up = 0; up < 3; up++) {
            world.setBlockAndUpdate(feet.above(up), water);
        }
        player.setDeltaMovement(0.0, -0.5, 0.0);
        Step step = tick(player);
        if (!player.isInWater()) {
            helper.fail("the mock never registered the water, so the water case measured ordinary air");
        }
        for (int up = 0; up < 3; up++) {
            world.setBlockAndUpdate(feet.above(up), Blocks.AIR.defaultBlockState());
        }
        return step;
    }

    // --- measurement ------------------------------------------------------------------------------------------

    /** One tick: how far down it moved, the vertical velocity it left behind, and how far it moved sideways. */
    private record Step(double descent, double velocity, double horizontal) {}

    private static Step tick(Player player) {
        Vec3 before = player.position();
        player.tick();
        Vec3 after = player.position();
        return new Step(before.y - after.y, player.getDeltaMovement().y, after.subtract(before).horizontalDistance());
    }

    private static List<Step> fall(Player player, int ticks) {
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < ticks; i++) {
            steps.add(tick(player));
        }
        return steps;
    }

    private static double fastest(List<Step> steps) {
        return steps.stream().mapToDouble(Step::descent).max().orElse(0.0);
    }

    private static void assertCapped(GameTestHelper helper, String caseName, List<Step> steps) {
        for (int i = 0; i < steps.size(); i++) {
            Step step = steps.get(i);
            if (step.descent() > CAP + EPSILON || step.velocity() < -CAP - EPSILON) {
                helper.fail(caseName + " broke the cap on tick " + (i + 1) + ": " + step);
            }
        }
    }

    private static void assertSame(GameTestHelper helper, String caseName, List<Step> expected, List<Step> actual) {
        for (int i = 0; i < expected.size(); i++) {
            Step want = expected.get(i);
            Step got = actual.get(i);
            if (Math.abs(want.descent() - got.descent()) > EPSILON
                    || Math.abs(want.velocity() - got.velocity()) > EPSILON) {
                helper.fail(caseName + " left vanilla's fall on tick " + (i + 1) + ": " + got + " against " + want);
            }
        }
    }

    private static void assertRatio(GameTestHelper helper, String caseName, double expected, double actual) {
        if (Math.abs(expected - actual) > 0.0001) {
            helper.fail(caseName + " gave " + actual + "x the plain air acceleration instead of " + expected + "x");
        }
    }

    // --- items ------------------------------------------------------------------------------------------------

    private static Holder<Enchantment> suspend(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SUSPEND);
    }

    private static ItemStack bow(GameTestHelper helper, int level) {
        return weapon(helper, Items.BOW, level);
    }

    /** {@code ItemStack.enchant} does not ask {@code supported_items}, which is how the crossbow gets one. */
    private static ItemStack weapon(GameTestHelper helper, Item item, int level) {
        ItemStack stack = new ItemStack(item);
        if (level > 0) {
            stack.enchant(suspend(helper), level);
        }
        return stack;
    }
}
