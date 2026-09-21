package aetherial.gametest;

import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.GameType;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import aetherial.enchant.AeThornsSuppression;

/**
 * Does the suppression actually reach vanilla's thorns? Four answers, in a running world.
 *
 * <p>These test the <b>mechanism</b>, not the roll. The roll is {@code BacklashChanceTest}'s job and it is
 * deliberately never certain — section 8 requires that even an item at zero integrity works occasionally — so
 * a test that swung until a backlash happened would be a test that sometimes does not. Instead each case says
 * outright what this hit decided, through the seam below, and then asks vanilla what it did about it.
 *
 * <h2>The seam</h2>
 *
 * <p>{@link AeThornsSuppression} cannot simply be armed before the attack: the mod's own listener arms it
 * again during the attack, from the real roll, and overwrites whatever a test put there. So the tests arm
 * from a listener of their own on the same event at {@link EventPriority#LOWEST}, which runs after the mod's
 * and therefore has the last word. Nothing about the path being tested is faked — the same window, the same
 * mixin, the same stacks — only the coin flip is replaced by a decision.
 *
 * <p><b>Each case asserts the hit landed.</b> Without that, "the attacker took no thorns damage" passes just
 * as well when the attack never connected, which is the way this whole file could quietly become worthless.
 */
public final class ThornsBacklashTests {
    /**
     * Thorns VII, and the level is doing two jobs.
     *
     * <p>It is four past the vanilla cap, so it is the kind of level this mod exists to hand out. It is also
     * past the point where vanilla's own chance saturates — {@code thorns.json} rolls at 0.15 per level, so
     * from VII the retaliation is certain. A test at III would fire 45% of the time and prove nothing.
     */
    private static final int THORNS_LEVEL = 7;

    /** What the current test wants armed once the mod's own listener has had its turn. Null between tests. */
    private static Consumer<LivingIncomingDamageEvent> arming;

    private ThornsBacklashTests() {}

    /** Adds the seam to the game bus. Called from the mod constructor, beside the backlash listeners. */
    public static void registerSeam(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, (LivingIncomingDamageEvent event) -> {
            if (arming != null) {
                arming.accept(event);
            }
        });
    }

    /** Files every case. Called from {@link RegisterGameTestsEvent}, which only fires when tests are enabled. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "thorns_retaliates_when_nothing_backlashed",
            ThornsBacklashTests::retaliatesWhenNothingBacklashed);
        AeGameTest.register(event, "thorns_is_silent_on_the_piece_that_backlashed",
            ThornsBacklashTests::silentOnTheBacklashedPiece);
        AeGameTest.register(event, "thorns_suppression_matches_the_stack_by_identity",
            ThornsBacklashTests::matchesByIdentity);
        AeGameTest.register(event, "thorns_suppression_leaves_the_other_piece_alone",
            ThornsBacklashTests::leavesTheOtherPieceAlone);
    }

    /**
     * The control. Nothing is suppressed, so the attacker takes thorns.
     *
     * <p>Arms an empty list rather than leaving the seam alone, because the mod's own roll might have fired
     * for real on a Thorns VII chestplate and armed something. Disarming is how this case stays a control
     * instead of being the roll's coin flip wearing one.
     */
    private static void retaliatesWhenNothingBacklashed(GameTestHelper helper) {
        Fixture fixture = Fixture.chestplateOnly(helper);
        arm(event -> AeThornsSuppression.arm(event.getEntity(), helper.getLevel().getGameTime(), List.of()));

        float taken = fixture.strike(helper);
        if (taken <= 0.0F) {
            helper.fail(Component.literal("vanilla's thorns did not fire at all, so nothing here is a test"));
        }
        helper.succeed();
    }

    /** The fix. The piece that backlashed does not also retaliate. */
    private static void silentOnTheBacklashedPiece(GameTestHelper helper) {
        Fixture fixture = Fixture.chestplateOnly(helper);
        arm(event -> AeThornsSuppression.arm(event.getEntity(), helper.getLevel().getGameTime(),
            List.of(new AeThornsSuppression.Piece(fixture.chestplate, thorns(helper)))));

        float taken = fixture.strike(helper);
        if (taken > 0.0F) {
            helper.fail(Component.literal("the attacker took " + taken + " from thorns that had turned inward"));
        }
        helper.succeed();
    }

    /**
     * The silent failure this whole design rests on not having.
     *
     * <p>Arms a <i>copy</i> of the chestplate — same item, same enchantments, equal by value, a different
     * object. If the suppression ever matched by value it would pass this case wrongly, and it would then also
     * silence a second identical piece the player happens to be wearing. The stack must be the one that
     * rolled, not one that looks like it.
     */
    private static void matchesByIdentity(GameTestHelper helper) {
        Fixture fixture = Fixture.chestplateOnly(helper);
        ItemStack lookalike = fixture.chestplate.copy();
        arm(event -> AeThornsSuppression.arm(event.getEntity(), helper.getLevel().getGameTime(),
            List.of(new AeThornsSuppression.Piece(lookalike, thorns(helper)))));

        float taken = fixture.strike(helper);
        if (taken <= 0.0F) {
            helper.fail(Component.literal("a copy of the chestplate suppressed the real one's thorns"));
        }
        helper.succeed();
    }

    /**
     * The granularity. One unlucky piece does not silence the rest of the set.
     *
     * <p>Two pieces carry Thorns; only the chestplate backlashed. The helmet is still owed its retaliation,
     * and a mixin aimed at the whole dispatch rather than at one enchantment on one item would have taken it
     * away.
     */
    private static void leavesTheOtherPieceAlone(GameTestHelper helper) {
        Fixture fixture = Fixture.chestplateAndHelmet(helper);
        arm(event -> AeThornsSuppression.arm(event.getEntity(), helper.getLevel().getGameTime(),
            List.of(new AeThornsSuppression.Piece(fixture.chestplate, thorns(helper)))));

        float taken = fixture.strike(helper);
        if (taken <= 0.0F) {
            helper.fail(Component.literal("the helmet's thorns went quiet along with the chestplate's"));
        }
        helper.succeed();
    }

    /** A player wearing enchanted armour and a zombie to hit them, with the one measurement they exist for. */
    private static final class Fixture {
        private final Player player;
        private final Zombie zombie;
        private final ItemStack chestplate;

        private Fixture(Player player, Zombie zombie, ItemStack chestplate) {
            this.player = player;
            this.zombie = zombie;
            this.chestplate = chestplate;
        }

        static Fixture chestplateOnly(GameTestHelper helper) {
            // Survival, not creative: a creative player is invulnerable, the hit would never land, and every
            // case here would pass for the wrong reason.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack chestplate = enchanted(helper, Items.NETHERITE_CHESTPLATE);
            player.setItemSlot(EquipmentSlot.CHEST, chestplate);
            return new Fixture(player, helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0)), chestplate);
        }

        static Fixture chestplateAndHelmet(GameTestHelper helper) {
            Fixture fixture = chestplateOnly(helper);
            fixture.player.setItemSlot(EquipmentSlot.HEAD, enchanted(helper, Items.NETHERITE_HELMET));
            return fixture;
        }

        /** Has the zombie hit the player, and answers with how much the zombie took back. */
        float strike(GameTestHelper helper) {
            ServerLevel level = helper.getLevel();
            float before = this.zombie.getHealth();

            if (!this.zombie.doHurtTarget(level, this.player)) {
                helper.fail(Component.literal("the zombie's attack did not land, so no post-attack effect ran"));
            }

            return before - this.zombie.getHealth();
        }
    }

    /**
     * A piece of armour with Thorns on it, and unbreakable — which is load-bearing, not tidiness.
     *
     * <p>Being hit damages worn armour, and that happens between the moment a test takes a copy of a stack
     * and the moment the suppression is checked. A damaged original and an undamaged copy differ by value, so
     * without this the identity case would pass even if the match were by value: it would be comparing two
     * stacks that had drifted apart, not proving that identity is what counts. Unbreakable holds them equal so
     * the only thing left to tell them apart is which object they are.
     *
     * <p>{@code UNBREAKABLE} is a {@code Unit} at 26.2, not the 1.21 record — {@code docs/API-NOTES-26.2.md}.
     */
    private static ItemStack enchanted(GameTestHelper helper, net.minecraft.world.item.Item item) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(thorns(helper), THORNS_LEVEL);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        return stack;
    }

    private static Holder<Enchantment> thorns(GameTestHelper helper) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.THORNS);
    }

    /**
     * Points the seam at this case's decision.
     *
     * <p>Left in place afterwards rather than cleared: the tests run one at a time and each one arms before it
     * strikes, so the next case's arming replaces this one. Clearing would need a finally the gametest
     * framework gives no obvious hook for, and a stale arming can only reach a hit that no test is watching.
     */
    private static void arm(Consumer<LivingIncomingDamageEvent> decision) {
        arming = decision;
    }
}
