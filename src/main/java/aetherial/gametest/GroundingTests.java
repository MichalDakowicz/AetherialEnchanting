package aetherial.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.BacklashAction;
import aetherial.integrity.AeIntegrity;

/**
 * Section 9's stabiliser, in a running world.
 *
 * <p>The arithmetic is unit-tested in {@code BacklashChanceTest} and needs nothing from a game. What these
 * cases answer is everything <i>around</i> it, and none of it is visible to a unit test:
 *
 * <ul>
 *   <li><b>Does the enchantment exist?</b> Grounding ships as generated datapack JSON like the other four, and
 *       a definition the game refuses to load is a stabiliser that silently never applies. Every case here
 *       looks it up by key, so a broken definition fails them all.
 *   <li><b>Does the roll find it on the stack?</b> The level is read by iterating the enchantment component and
 *       matching a {@code ResourceKey}, which is the kind of thing that compiles perfectly and matches nothing.
 *   <li><b>Is it itself harmless?</b> That is not a line of code anywhere -- it is the <i>absence</i> of an
 *       {@code enchantment_backlash} entry and the absence of a row in section 7's table, and an absence is
 *       exactly what a unit test cannot assert against a registry it does not have.
 * </ul>
 *
 * <p><b>Nothing here rolls.</b> These read {@link AeBacklashRoll#chanceFor}, which is the same walk over the
 * same two gates that the roll itself does and takes no random source -- so the cases are about whether the
 * stabiliser is <i>seen</i>, which is deterministic, rather than about whether a backlash happened, which
 * section 8 forbids ever being certain. A test that swung until a backlash fired would be a test that
 * sometimes does not.
 */
public final class GroundingTests {
    /** The enchantment the item is being protected <em>from</em>: dangerous at level one, and melee-flavoured. */
    private static final ResourceKey<Enchantment> DANGER = AeEnchantments.SIPHON;

    private GroundingTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "grounding_lowers_the_stated_chance", GroundingTests::lowersTheChance);
        AeGameTest.register(event, "grounding_cannot_make_an_item_safe", GroundingTests::neverReachesImmunity);
        AeGameTest.register(event, "grounding_does_not_itself_backlash", GroundingTests::isHarmless);
        AeGameTest.register(event, "grounding_still_helps_a_dry_pool", GroundingTests::helpsWhenDepleted);
    }

    private static void lowersTheChance(GameTestHelper helper) {
        RegistryAccess access = helper.getLevel().registryAccess();

        double plain = AeBacklashRoll.chanceFor(access, dangerous(helper, 0), BacklashAction.MELEE_ATTACK);
        double grounded = AeBacklashRoll.chanceFor(access, dangerous(helper, 1), BacklashAction.MELEE_ATTACK);

        // Measured against the same item without the stabiliser rather than against a number, so the case
        // survives every tuning pass on a curve whose constants are all still open.
        if (plain <= 0.0) {
            helper.fail(Component.literal("the unstabilised sword was not dangerous, so nothing is being tested"));
        }
        if (grounded >= plain) {
            helper.fail(Component.literal("Grounding changed nothing: " + grounded + " against " + plain));
        }
        helper.succeed();
    }

    private static void neverReachesImmunity(GameTestHelper helper) {
        RegistryAccess access = helper.getLevel().registryAccess();
        int ceiling = holder(helper, AeEnchantments.GROUNDING).value().getMaxLevel();

        double grounded = AeBacklashRoll.chanceFor(access, dangerous(helper, ceiling), BacklashAction.MELEE_ATTACK);

        if (grounded <= 0.0) {
            helper.fail(Component.literal(
                "Grounding " + ceiling + " made the item perfectly safe, which ends the mod's argument"));
        }
        helper.succeed();
    }

    private static void isHarmless(GameTestHelper helper) {
        RegistryAccess access = helper.getLevel().registryAccess();

        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.enchant(holder(helper, AeEnchantments.GROUNDING), 1);

        // Nothing else on the item, so any chance at all is Grounding's own -- which would mean it had been
        // given a backlash timing or a row in section 7's table, and an enchantment that exists to make
        // backlash rarer backlashing on its own is the one outcome that would be absurd rather than merely
        // wrong. Neither of those is a line of code to read; both are absences, which is why this is a test.
        double chance = AeBacklashRoll.chanceFor(access, sword, BacklashAction.MELEE_ATTACK);

        if (chance > 0.0) {
            helper.fail(Component.literal("the stabiliser can backlash on its own, at " + chance));
        }
        helper.succeed();
    }

    private static void helpsWhenDepleted(GameTestHelper helper) {
        RegistryAccess access = helper.getLevel().registryAccess();

        double plain = AeBacklashRoll.chanceFor(access, dry(helper, 0), BacklashAction.MELEE_ATTACK);
        double grounded = AeBacklashRoll.chanceFor(access, dry(helper, 1), BacklashAction.MELEE_ATTACK);

        // The user's own answer to still-open 25's tail: yes, it reaches the zero state, at a smaller rate. The
        // rate is BacklashChance's business; what this case pins is that the depleted branch is not a place the
        // stabiliser silently stops being read at all.
        if (grounded >= plain) {
            helper.fail(Component.literal(
                "Grounding did nothing on a dry pool: " + grounded + " against " + plain));
        }
        helper.succeed();
    }

    /** A sword carrying something dangerous, and optionally some Grounding to hold it down. */
    private static ItemStack dangerous(GameTestHelper helper, int groundingLevel) {
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        sword.enchant(holder(helper, DANGER), 1);
        if (groundingLevel > 0) {
            sword.enchant(holder(helper, AeEnchantments.GROUNDING), groundingLevel);
        }
        return sword;
    }

    /** The same sword with a pool that has been emptied, which is what puts the curve on its depleted branch. */
    private static ItemStack dry(GameTestHelper helper, int groundingLevel) {
        ItemStack sword = dangerous(helper, groundingLevel);
        AeIntegrity.ensurePool(sword, 8);
        AeIntegrity.spend(sword, 8);
        if (!AeIntegrity.isDepleted(sword)) {
            helper.fail(Component.literal("the test item is not actually depleted, so the branch is not reached"));
        }
        return sword;
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
