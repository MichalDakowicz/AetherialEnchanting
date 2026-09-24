package aetherial.gametest;

import java.util.List;
import java.util.function.DoubleSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.enchant.AeUnbreakable;
import aetherial.extract.AeExtraction;
import aetherial.extract.AeOverCapExtraction;
import aetherial.extract.ExtractionCost;
import aetherial.extract.OverCapVerdict;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.registry.AeBlocks;
import aetherial.ritual.AeRitualDice;

/**
 * Section 5's over-cap extraction ritual, in a running world.
 *
 * <p>The decision, the price and the odds are unit-tested and need no game. What these answer is everything the
 * arithmetic cannot see, and one thing in particular that no other suite in this mod has ever had to check:
 * <b>that a failure keeps the price and returns the item untouched</b>. Section 5 spells that outcome out, and
 * it is the one place in the mod where a player legitimately pays and receives nothing — so an implementation
 * that got it subtly wrong in either direction (refunding, or eating the enchantment) would look like a working
 * feature from every angle except the one that matters.
 *
 * <p><b>The coin is forced, and this is the only suite allowed to touch it.</b> {@code AeGameTests} holds
 * {@code AeRitualDice.NEVER_FAILS} for the whole server so that no case elsewhere is ambushed by a roll; the
 * failure case here holds {@code ALWAYS_FAILS} and restores <b>what was there before</b> rather than releasing,
 * which is the discipline {@code BacklashRollTests} established and the bug {@code AeBacklashDice} documents.
 *
 * <p><b>Depths, and where they come from.</b> Sharpness caps at V, so a VI is depth one and a VII is depth two.
 * A room's Brazier reach is {@code floor(effectiveCount ^ 0.5)}, so one clear Brazier reaches depth one and
 * four are needed for depth two — which is what makes a single-Brazier room the natural home for the reach
 * refusal below.
 *
 * <p><b>Nothing here goes through the menu's button.</b> That path is one packet and one bitmask read;
 * {@code AltarMenuTests} owns the wire, and what is under test here is the operation, where an item, a library,
 * two currencies and a coin can disagree with each other.
 */
public final class OverCapRitualTests {
    /** Comfortably more than any case here stakes, so a failure reads as a difference and not as a floor. */
    private static final int RICH = 100_000;

    private OverCapRitualTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "over_cap_ritual_moves_the_level_to_the_shelf", OverCapRitualTests::moves);
        AeGameTest.register(event, "over_cap_ritual_lifts_unbreaking_seal",
            OverCapRitualTests::liftsUnbreakingSeal);
        AeGameTest.register(event, "over_cap_ritual_clears_unused_integrity",
            OverCapRitualTests::clearsUnusedIntegrity);
        AeGameTest.register(event, "over_cap_ritual_charges_the_ritual_price", OverCapRitualTests::charges);
        AeGameTest.register(event, "over_cap_ritual_failure_keeps_the_price_and_the_item",
            OverCapRitualTests::failureKeepsThePrice);
        AeGameTest.register(event, "over_cap_ritual_needs_brazier_reach", OverCapRitualTests::needsReach);
        AeGameTest.register(event, "over_cap_ritual_takes_one_at_a_time", OverCapRitualTests::oneAtATime);
        AeGameTest.register(event, "over_cap_ritual_refuses_a_mixed_selection", OverCapRitualTests::refusesMixed);
        AeGameTest.register(event, "over_cap_ritual_refuses_a_cursed_over_cap_level",
            OverCapRitualTests::refusesACursedOverCapLevel);
        AeGameTest.register(event, "over_cap_ritual_refusal_is_free", OverCapRitualTests::refusalIsFree);
    }

    /** The whole point of the feature: an over-cap level ordinary extraction refuses does come off here. */
    private static void moves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);

        AeOverCapExtraction.Result result = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (!result.verdict().allowed()) {
            helper.fail(Component.literal("the altar refused the ritual: " + result.verdict()));
        }
        if (!result.succeeded()) {
            helper.fail(Component.literal("the held coin let the ritual fail"));
        }

        if (!sword.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("the over-cap level is still on the sword"));
        }

        if (altar.blankBooks(level) != 15) {
            helper.fail(Component.literal("the ritual did not consume exactly one ordinary book"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("the ritual filed directly instead of returning a transport book"));
        }
        helper.succeed();
    }

    private static void liftsUnbreakingSeal(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        ItemStack sword = enchanted(helper, Enchantments.UNBREAKING, 4);
        sword.setDamageValue(17);
        // A migrated or command-edited item may carry the altar marker below today's ceiling. The marker,
        // rather than an assumed numeric level, is the proof that this unbreakability belongs to the altar.
        if (!AeUnbreakable.seal(sword)) {
            helper.fail(Component.literal("fixture could not seal the sword"));
        }

        AeOverCapExtraction.Result result = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (!result.succeeded() || AeUnbreakable.isSealedByAltar(sword)
                || !sword.isDamageableItem() || sword.getDamageValue() != 17) {
            helper.fail(Component.literal("successful Unbreaking extraction kept the altar seal or lost its wear"));
        }
        helper.succeed();
    }

    private static void clearsUnusedIntegrity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);
        AeIntegrityGrant.ensureFor(level.registryAccess(), sword);
        if (!AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("fixture could not grant integrity"));
        }

        AeOverCapExtraction.Result result = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (!result.succeeded() || AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("successful extraction left an unused integrity pool"));
        }
        helper.succeed();
    }

    /**
     * The ritual price, not the ordinary one.
     *
     * <p>Asserted against both functions rather than against a number, so the case survives every tuning pass
     * on constants that are all still provisional — and the second half is what makes it a real test. Checking
     * only that the cost equals {@code ritualEssenceFor} would still pass if that function were quietly made an
     * alias of the ordinary one, which is exactly the regression section 5 cannot afford.
     */
    private static void charges(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        pullAll(level, altar, purse, enchanted(helper, Enchantments.SHARPNESS, 6));

        int expected = ExtractionCost.ritualEssenceFor(6, 1);
        if (purse.essenceSpent() != expected) {
            helper.fail(Component.literal("essence staked was " + purse.essenceSpent()
                + " rather than " + expected));
        }
        if (purse.experienceSpent() != ExtractionCost.ritualExperienceFor(6, 1)) {
            helper.fail(Component.literal("experience staked was " + purse.experienceSpent()
                + " rather than " + ExtractionCost.ritualExperienceFor(6, 1)));
        }
        if (purse.essenceSpent() <= ExtractionCost.essenceFor(6)) {
            helper.fail(Component.literal("the ritual cost no more than an ordinary pull would have"));
        }
        helper.succeed();
    }

    /**
     * Section 5's failure, verbatim: <b>nothing is removed and nothing is destroyed, and the player loses the
     * XP and essence the ritual cost.</b>
     *
     * <p>Every clause is an assertion here, because each one fails differently and all three are silent. A
     * refund makes the gamble a slow success; an item stripped anyway makes it a punishment section 5 rejected;
     * a book filed anyway duplicates the enchantment outright.
     */
    private static void failureKeepsThePrice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);

        // Restores what was held rather than releasing -- AeGameTests holds NEVER_FAILS underneath, and a
        // release would hand every case after this one back to the live random.
        DoubleSupplier before = AeRitualDice.heldRolls();
        AeOverCapExtraction.Result result;
        try {
            AeRitualDice.hold(AeRitualDice.ALWAYS_FAILS);
            result = pullAll(level, altar, purse, sword);
        } finally {
            AeRitualDice.hold(before);
        }

        if (!result.ran()) {
            helper.fail(Component.literal("the ritual never ran: " + result.verdict()));
        }
        if (result.succeeded()) {
            helper.fail(Component.literal("the forced coin did not reach the roll"));
        }

        if (purse.essenceSpent() != ExtractionCost.ritualEssenceFor(6, 1)) {
            helper.fail(Component.literal("a failed ritual refunded: " + purse.essenceSpent() + " essence spent"));
        }
        if (sword.getEnchantments().getLevel(holder(helper, Enchantments.SHARPNESS)) != 6) {
            helper.fail(Component.literal("a failed ritual took the enchantment anyway"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a failed ritual filed it anyway: " + altar.library(level)));
        }
        if (altar.blankBooks(level) != 16) {
            helper.fail(Component.literal("a failed ritual consumed its blank book"));
        }
        helper.succeed();
    }

    /**
     * Section 14's depth rule, pointed backwards — and section 5's own stated risk is why it is here at all.
     *
     * <p>A Sharpness VII is depth two and one Brazier reaches depth one. Without this gate a player with a
     * single Brazier could buy a deep item from a trader and pull a level their room could never have made,
     * which is the bypass of the altar's cost curve that section 5 names as the one danger the numbers must
     * watch.
     */
    private static void needsReach(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 7);

        AeOverCapExtraction.Result result = pullAll(level, altar, purse, sword);
        if (result.verdict() != OverCapVerdict.NEEDS_MORE_BRAZIERS) {
            helper.fail(Component.literal("a depth-two pull in a one-Brazier room came back as "
                + result.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the out-of-reach ritual was charged for"));
        }
        helper.succeed();
    }

    /**
     * One per ritual, whatever the Unbinding Stones say.
     *
     * <p>Four stones, which is deliberate: ordinary extraction would take four enchantments in this room, so a
     * case run in a bare one would pass with the rule deleted.
     */
    private static void oneAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 4, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);
        sword.enchant(holder(helper, Enchantments.KNOCKBACK), 3);

        AeOverCapExtraction.Result both = pullAll(level, altar, purse, sword);
        if (both.verdict() != OverCapVerdict.ONE_AT_A_TIME) {
            helper.fail(Component.literal("two over-cap levels at once came back as " + both.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the over-large ritual was charged for"));
        }

        // And one of them goes through, so the case is about the rule rather than about the room being broken.
        List<AeExtraction.Candidate> one = List.of(AeOverCapExtraction.candidates(sword).getFirst());
        AeOverCapExtraction.Result single = AeOverCapExtraction.perform(level, altar, purse, sword, one);
        if (!single.verdict().allowed()) {
            helper.fail(Component.literal("the room would not even take one: " + single.verdict()));
        }
        helper.succeed();
    }

    /**
     * The selection the screen cannot build and a packet can.
     *
     * <p>Ordinary extraction is cheaper, safer and batched; charging a ritual price for something that door
     * takes for a fraction of it would be the altar quietly overcharging, so the mixed selection belongs to
     * neither operation.
     */
    private static void refusesMixed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 2);

        // Every candidate, not AeOverCapExtraction.candidates -- which filters to the ritualable ones and so
        // cannot produce a mixed selection at all. The first version of this case used the filtered list and
        // passed with the gate deleted, which is the falsification catching a test that tested nothing: what
        // arrives over the wire is a bitmask read against the *whole* candidate list, so that is what the
        // refusal has to be fed.
        List<AeExtraction.Candidate> mixed = AeExtraction.candidates(sword);

        AeOverCapExtraction.Result result = AeOverCapExtraction.perform(level, altar, purse, sword, mixed);
        if (result.verdict() != OverCapVerdict.NOT_OVER_CAP) {
            helper.fail(Component.literal("a mixed selection came back as " + result.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the mixed selection was charged for"));
        }
        helper.succeed();
    }

    /**
     * A curse pushed past its own cap belongs to <b>neither</b> door, and that gap is section 6 rather than an
     * oversight.
     *
     * <p>The item also carries an ordinary over-cap level, and that is not decoration: without it the answer
     * would be {@code NOTHING_OVER_CAP} — true, but reached by a branch that never looks at the curse — and
     * this case would pass with the curse gate deleted.
     */
    private static void refusesACursedOverCapLevel(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);

        // Binding Curse caps at one level, so a II is over cap by the same arithmetic Sharpness VI is.
        sword.enchant(holder(helper, Enchantments.BINDING_CURSE), 2);

        List<AeExtraction.Candidate> cursed = AeExtraction.candidates(sword).stream()
            .filter(AeExtraction.Candidate::curse).toList();

        AeOverCapExtraction.Result result = AeOverCapExtraction.perform(level, altar, purse, sword, cursed);
        if (result.verdict() != OverCapVerdict.CURSED) {
            helper.fail(Component.literal("a cursed over-cap level came back as " + result.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the refused curse was charged for"));
        }
        helper.succeed();
    }

    /**
     * The property worth the most, and the one every other suite here also guards: <b>a refusal costs
     * nothing</b>.
     *
     * <p>Shelves and a Brazier but no Unbinding Stone, so the refusal lands after the library and the reach
     * have both been asked about and before anything is staked — which is exactly the window a half-done
     * implementation leaks in.
     */
    private static void refusalIsFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 0, 2, 1);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);

        AeOverCapExtraction.Result result = pullAll(level, altar, purse, sword);
        if (result.verdict() != OverCapVerdict.NEEDS_UNBINDING_STONE) {
            helper.fail(Component.literal("a room with no Unbinding Stone came back as " + result.verdict()));
        }
        if (result.ran()) {
            helper.fail(Component.literal("a refused ritual rolled anyway"));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("a refusal took " + purse.essenceSpent() + " essence and "
                + purse.experienceSpent() + " experience"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a refusal filed something anyway: " + altar.library(level)));
        }
        if (sword.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("a refusal stripped the sword anyway"));
        }
        helper.succeed();
    }

    /** Stakes everything the ritual could take, which is what makes the one-at-a-time rule visible. */
    private static AeOverCapExtraction.Result pullAll(ServerLevel level, AltarBlockEntity altar, TestPurse purse,
                                                      ItemStack stack) {
        return AeOverCapExtraction.perform(level, altar, purse, stack, AeOverCapExtraction.candidates(stack));
    }

    /** A sword carrying one enchantment at a level, written straight to the component. */
    private static ItemStack enchanted(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, key), level);
        return sword;
    }

    /**
     * An altar with a room around it.
     *
     * <p>The three roles are placed along three different axes so that a case asking for none of one of them
     * gets none — the gametest runner lays structures close enough that a component on a shared axis can be
     * seen from a neighbouring test's altar, which is the same hazard {@code AltarSurveyTests} answers by
     * asserting on deltas.
     */
    private static AltarBlockEntity room(GameTestHelper helper, int stones, int shelves, int braziers) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, AeBlocks.ALTAR.get());
        for (int i = 0; i < stones; i++) {
            helper.setBlock(at.offset(2 + i, 0, 0), AeBlocks.UNBINDING_STONE.get());
        }
        for (int i = 0; i < shelves; i++) {
            helper.setBlock(at.offset(0, 0, 2 + i), AeBlocks.SHELF.get());
        }
        for (int i = 0; i < braziers; i++) {
            helper.setBlock(at.offset(0, 2 + i, 0), AeBlocks.BRAZIER.get());
        }
        BlockPos storagePos = at.offset(-2, 0, 0);
        helper.setBlock(storagePos, AeBlocks.BOOK_STORAGE.get());
        helper.getBlockEntity(storagePos, BookStorageBlockEntity.class).insert(new ItemStack(Items.BOOK, 16));
        return helper.getBlockEntity(at, AltarBlockEntity.class);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
