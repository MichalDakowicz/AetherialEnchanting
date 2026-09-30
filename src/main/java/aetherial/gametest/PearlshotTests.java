package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/**
 * Real item clicks and releases catch the draw's ammo rule, projectile replacement and combined volleys.
 *
 * <p>The first two cases called only {@code releaseUsing}, on survival players, so neither of the paths behind
 * the user's report ("it doesnt throw the pearl and shifting with pearl in offhand will just throw it instead of
 * loading the bow") was ever run: nothing clicked the bow, and the one creative case asked a mock player that was
 * never given creative's infinite materials. The last two cases are those paths.
 */
public final class PearlshotTests {
    private PearlshotTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "pearlshot_bow_needs_arrow_but_keeps_it", PearlshotTests::bow);
        AeGameTest.register(event, "pearlshot_crossbow_fires_arrow_and_pearl", PearlshotTests::crossbow);
        AeGameTest.register(event, "pearlshot_creative_bow_fires_pearl_without_arrows", PearlshotTests::creative);
        AeGameTest.register(event, "pearlshot_bow_without_arrow_keeps_click_from_offhand_pearl",
            PearlshotTests::noArrowClick);
    }

    private static void bow(GameTestHelper helper) {
        Holder<Enchantment> enchantment = enchantment(helper);
        if (enchantment.value().getMaxLevel() != 1
                || !new ItemStack(Items.BOW).supportsEnchantment(enchantment)
                || !new ItemStack(Items.CROSSBOW).supportsEnchantment(enchantment)) {
            helper.fail(Component.literal("Pearlshot must have one level on bows and crossbows"));
        }
        Player shooter = shooter(helper, GameType.SURVIVAL);
        ItemStack bow = enchantedBow(helper);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        if (((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20)
                || shooter.getOffhandItem().getCount() != 2) {
            helper.fail(Component.literal("Pearlshot bow fired without an available arrow"));
        }
        shooter.getInventory().add(new ItemStack(Items.ARROW, 2));
        int before = shooter.getInventory().countItem(Items.ARROW);
        if (!((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), shooter, 72000 - 20)) {
            helper.fail(Component.literal("Pearlshot bow shot was refused"));
        }
        if (shooter.getInventory().countItem(Items.ARROW) != before
                || shooter.getOffhandItem().getCount() != 1) {
            helper.fail(Component.literal("Pearlshot bow ammo cost wrong"));
        }
        AABB near = around(shooter);
        if (!helper.getLevel().getEntitiesOfClass(AbstractArrow.class, near).isEmpty()) {
            helper.fail(Component.literal("Pearlshot bow also fired an arrow"));
        }
        List<ThrownEnderpearl> pearls = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near);
        if (pearls.size() != 1 || Math.abs(pearls.getFirst().getDeltaMovement().length() - 3.0) > 0.1) {
            helper.fail(Component.literal("Pearlshot bow pearl missing or wrong speed"));
        }
        pearls.getFirst().discard();
        helper.succeed();
    }

    private static void crossbow(GameTestHelper helper) {
        Player shooter = shooter(helper, GameType.SURVIVAL);
        ItemStack crossbow = new ItemStack(Items.CROSSBOW);
        crossbow.enchant(enchantment(helper), 1);
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.ARROW))));
        shooter.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
            InteractionHand.MAIN_HAND, crossbow, 3.15F, 1.0F, null);
        AABB near = around(shooter);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, near);
        List<ThrownEnderpearl> pearls = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near);
        if (arrows.size() != 1 || pearls.size() != 1 || shooter.getOffhandItem().getCount() != 1
                || Math.abs(pearls.getFirst().getDeltaMovement().length()
                    - arrows.getFirst().getDeltaMovement().length()) > 0.1) {
            helper.fail(Component.literal("Pearlshot crossbow failed to fire arrow and matching-speed pearl"));
        }
        arrows.getFirst().discard();
        pearls.getFirst().discard();
        crossbow.set(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.ofNonEmpty(List.of(new ItemStack(Items.FIREWORK_ROCKET))));
        ((CrossbowItem)crossbow.getItem()).performShooting(helper.getLevel(), shooter,
            InteractionHand.MAIN_HAND, crossbow, 1.6F, 1.0F, null);
        if (!helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near).isEmpty()
                || shooter.getOffhandItem().getCount() != 1) {
            helper.fail(Component.literal("Pearlshot added pearl to firework-only shot"));
        }
        helper.succeed();
    }

    /**
     * Creative with no arrow anywhere: the click draws, a full-draw release launches the pearl at arrow speed and
     * no arrow, and creative keeps its pearl. This replaces the first build's assertion that the same player could
     * <em>not</em> fire — the reading of the rule that caused the report, and one which that assertion never
     * actually checked, because its mock player had no infinite materials and vanilla refused the release first.
     */
    private static void creative(GameTestHelper helper) {
        Player creative = shooter(helper, GameType.CREATIVE);
        if (!creative.hasInfiniteMaterials()) {
            helper.fail(Component.literal("mock creative player has no infinite materials; the case proves nothing"));
        }
        ItemStack bow = enchantedBow(helper);
        creative.setItemInHand(InteractionHand.MAIN_HAND, bow);
        creative.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL));
        InteractionResult answer = bow.use(helper.getLevel(), creative, InteractionHand.MAIN_HAND);
        boolean drawing = creative.isUsingItem() && creative.getUseItem().is(Items.BOW);
        if (!(answer instanceof InteractionResult.Success) || !drawing) {
            helper.fail(Component.literal("creative Pearlshot bow with no arrows did not draw: answered " + answer
                + ", drawing " + drawing));
        }
        boolean fired = ((BowItem)bow.getItem()).releaseUsing(bow, helper.getLevel(), creative, 72000 - 20);
        creative.stopUsingItem();
        AABB near = around(creative);
        List<AbstractArrow> arrows = helper.getLevel().getEntitiesOfClass(AbstractArrow.class, near);
        List<ThrownEnderpearl> pearls = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class, near);
        double speed = pearls.size() == 1 ? pearls.getFirst().getDeltaMovement().length() : Double.NaN;
        // Gone before any verdict, so a failing run does not leave a pearl in flight to land and teleport a mock
        // player that is not in the level.
        arrows.forEach(Entity::discard);
        pearls.forEach(Entity::discard);
        if (!fired || !arrows.isEmpty() || pearls.size() != 1 || !(Math.abs(speed - 3.0) <= 0.1)) {
            helper.fail(Component.literal("creative Pearlshot release: fired " + fired + ", arrows " + arrows.size()
                + ", pearls " + pearls.size() + ", pearl speed " + speed));
        }
        if (!creative.getOffhandItem().is(Items.ENDER_PEARL) || creative.getOffhandItem().getCount() != 1
                || creative.getInventory().countItem(Items.ARROW) != 0) {
            helper.fail(Component.literal("creative Pearlshot shot spent its pearl or conjured an arrow"));
        }
        helper.succeed();
    }

    /**
     * Survival, armed, no arrow: the click stays with the bow, which does nothing, instead of passing to the
     * offhand and throwing the pearl by hand. Then an arrow is added and the same click draws, so the case also
     * proves the refusal is not simply refusing every armed click.
     *
     * <p>The loop below is {@code Minecraft.startUseItem}'s item half, which is client code and cannot run here:
     * each hand in turn, main hand first, stopping at the first {@code Success}. The client decides with the very
     * {@code ItemStack.use} call made here, and the server only ever hears about the hands the client tried, so
     * this is the decision the bug was in — but it is a model of the client, not the client itself.
     */
    private static void noArrowClick(GameTestHelper helper) {
        Player shooter = shooter(helper, GameType.SURVIVAL);
        ItemStack bow = enchantedBow(helper);
        shooter.setItemInHand(InteractionHand.MAIN_HAND, bow);
        shooter.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.ENDER_PEARL, 2));
        InteractionResult bowAnswer = InteractionResult.PASS;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = shooter.getItemInHand(hand);
            if (held.isEmpty()) {
                continue;
            }
            InteractionResult answer = held.use(helper.getLevel(), shooter, hand);
            if (hand == InteractionHand.MAIN_HAND) {
                bowAnswer = answer;
            }
            if (answer instanceof InteractionResult.Success) {
                break;
            }
        }
        List<ThrownEnderpearl> thrown = helper.getLevel().getEntitiesOfClass(ThrownEnderpearl.class,
            around(shooter));
        thrown.forEach(Entity::discard);
        if (!(bowAnswer instanceof InteractionResult.Success) || shooter.isUsingItem()
                || shooter.getOffhandItem().getCount() != 2 || !thrown.isEmpty()) {
            helper.fail(Component.literal("armed Pearlshot bow with no arrow let the click through: bow answered "
                + bowAnswer + ", drawing " + shooter.isUsingItem() + ", pearls in hand "
                + shooter.getOffhandItem().getCount() + ", pearls thrown " + thrown.size()));
        }
        shooter.getInventory().add(new ItemStack(Items.ARROW));
        InteractionResult drawn = bow.use(helper.getLevel(), shooter, InteractionHand.MAIN_HAND);
        boolean drawing = shooter.isUsingItem() && shooter.getUseItem().is(Items.BOW);
        shooter.stopUsingItem();
        if (!(drawn instanceof InteractionResult.Success) || !drawing
                || shooter.getInventory().countItem(Items.ARROW) != 1 || shooter.getOffhandItem().getCount() != 2) {
            helper.fail(Component.literal("armed Pearlshot bow with an arrow did not draw cleanly: answered "
                + drawn + ", drawing " + drawing));
        }
        helper.succeed();
    }

    private static Holder<Enchantment> enchantment(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.PEARLSHOT);
    }

    private static ItemStack enchantedBow(GameTestHelper helper) {
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(enchantment(helper), 1);
        return bow;
    }

    /**
     * A crouching mock player on the structure's own column, where entity queries are reliable.
     *
     * <p>The abilities are set by hand because {@code GameTestHelper.makeMockPlayer} only overrides
     * {@code gameMode()} and never calls {@code updatePlayerAbilities}, which {@code makeMockServerPlayer} does. So
     * a "creative" mock answers {@code isCreative()} but has no {@code instabuild}: its
     * {@code hasInfiniteMaterials()} is false, it gets no creative ammo from {@code getProjectile}, and it spends
     * pearls. The first build's creative assertion passed on exactly that.
     */
    private static Player shooter(GameTestHelper helper, GameType type) {
        Player shooter = helper.makeMockPlayer(type);
        type.updatePlayerAbilities(shooter.getAbilities());
        BlockPos origin = helper.absolutePos(new BlockPos(0, 2, 0));
        shooter.setPos(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
        shooter.setXRot(0.0F);
        shooter.setYRot(0.0F);
        shooter.setShiftKeyDown(true);
        return shooter;
    }

    private static AABB around(Player shooter) {
        return new AABB(shooter.position(), shooter.position()).inflate(4.0);
    }
}
