package aetherial.gametest;

import java.util.List;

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
import aetherial.enchant.AeEnchantments;
import aetherial.extract.AeExtraction;
import aetherial.extract.ExtractionCost;
import aetherial.extract.ExtractionVerdict;
import aetherial.extract.Purse;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;
import aetherial.registry.AeBlocks;

/**
 * Section 5's extraction, in a running world.
 *
 * <p>The decision and the price are unit-tested and need no game. What these answer is everything the
 * arithmetic cannot see: that the enchantment actually leaves the stack, that it actually arrives on a shelf,
 * that the right currencies are actually taken, and — the case worth the most — that <b>a refusal costs nothing</b>.
 * A verdict that says no and takes the essence anyway would be the worst bug this feature could have, and it
 * is invisible to every test that only checks the verdict.
 *
 * <p><b>The pockets are a fake, and that is forced rather than convenient.</b> Essence is a synced attachment,
 * and at 26.2 merely reading one on a mock server player throws — the trap in {@code docs/API-NOTES-26.2.md}
 * that already cost {@code RenewalTests} a case. {@code AeExtraction} therefore takes a {@link Purse}, and what
 * these cases substitute is the only faked step: the item, the room, the shelves, the library and the whole
 * decision are real.
 *
 * <p><b>Nothing here goes through the menu's button.</b> That path is one packet and one bitmask read, and
 * {@code AltarMenuTests} owns the wire; what is under test here is the operation, which is where an item, a
 * library and two currencies can disagree with each other.
 */
public final class ExtractionTests {
    /** Comfortably more than any case here spends, so a failure reads as a difference and not as a floor. */
    private static final int RICH = 5000;

    private ExtractionTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "extraction_moves_the_enchantment_to_the_shelf", ExtractionTests::moves);
        AeGameTest.register(event, "extraction_clears_unused_integrity", ExtractionTests::clearsUnusedIntegrity);
        AeGameTest.register(event, "extraction_charges_vanilla_essence_only", ExtractionTests::chargesVanilla);
        AeGameTest.register(event, "extraction_charges_aetherial_experience", ExtractionTests::chargesAetherial);
        AeGameTest.register(event, "extraction_refuses_an_over_cap_level", ExtractionTests::refusesOverCap);
        AeGameTest.register(event, "extraction_refuses_a_curse", ExtractionTests::refusesACurse);
        AeGameTest.register(event, "extraction_needs_an_unbinding_stone", ExtractionTests::needsAStone);
        AeGameTest.register(event, "extraction_takes_nothing_when_it_refuses", ExtractionTests::refusalIsFree);
        AeGameTest.register(event, "extraction_explains_what_it_cannot_take",
            ExtractionTests::explainsWhatItCannotTake);
        AeGameTest.register(event, "extraction_batch_is_capped_by_the_room", ExtractionTests::batchIsCapped);
    }

    private static void moves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 3);

        ExtractionVerdict verdict = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (!verdict.allowed()) {
            helper.fail(Component.literal("the altar refused an ordinary extraction: " + verdict));
        }

        if (!sword.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("the enchantment is still on the sword"));
        }
        // The player report this case now carries: an emptied sword that the Inscription page could never list
        // anything for again, because extraction left a removal marker in its components. AeItemEnchantments.
        if (!net.minecraft.world.item.enchantment.EnchantmentHelper.canStoreEnchantments(sword)) {
            helper.fail(Component.literal("extracting the last enchantment left the sword unable to hold any"));
        }
        if (altar.blankBooks(level) != 15) {
            helper.fail(Component.literal("extraction did not consume exactly one ordinary book"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("extraction filed directly instead of returning a transport book"));
        }
        helper.succeed();
    }

    private static void clearsUnusedIntegrity(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack sword = enchanted(helper, AeEnchantments.SIPHON, 1);
        AeIntegrityGrant.ensureFor(level.registryAccess(), sword);
        if (!AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("fixture could not grant integrity"));
        }

        ExtractionVerdict verdict = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (!verdict.allowed() || AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("ordinary extraction left an unused integrity pool"));
        }
        helper.succeed();
    }

    private static void chargesVanilla(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        TestPurse purse = new TestPurse(RICH, 0);

        ExtractionVerdict verdict = pullAll(level, altar, purse, enchanted(helper, Enchantments.SHARPNESS, 3));
        if (!verdict.allowed()) {
            helper.fail(Component.literal("ordinary vanilla extraction needed XP: " + verdict));
        }

        // Measured against the cost function rather than against a number, so the case survives every tuning
        // pass on constants that are all still provisional.
        if (purse.essenceSpent() != ExtractionCost.essenceFor(3)) {
            helper.fail(Component.literal("essence spent was " + purse.essenceSpent()
                + " rather than " + ExtractionCost.essenceFor(3)));
        }
        if (purse.experienceSpent() != 0) {
            helper.fail(Component.literal("ordinary vanilla extraction spent XP"));
        }
        helper.succeed();
    }

    private static void chargesAetherial(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack sword = enchanted(helper, AeEnchantments.SIPHON, 1);
        sword.enchant(holder(helper, Enchantments.SHARPNESS), 3);
        List<AeExtraction.Candidate> all = AeExtraction.candidates(sword);
        ExtractionVerdict.Price mixedPrice = AeExtraction.priceOf(new TestPurse(RICH, RICH), all);
        int expectedEssence = ExtractionCost.essenceFor(1) + ExtractionCost.essenceFor(3);
        if (mixedPrice.essenceCost() != expectedEssence
                || mixedPrice.experienceCost() != ExtractionCost.experienceFor(1)) {
            helper.fail(Component.literal("mixed selection price charged the wrong currencies"));
        }

        List<AeExtraction.Candidate> siphon = all.stream()
            .filter(candidate -> candidate.enchantment().is(AeEnchantments.SIPHON))
            .toList();
        TestPurse poor = new TestPurse(RICH, 0);
        ExtractionVerdict refused = AeExtraction.perform(level, altar, poor, sword, siphon);
        if (refused != ExtractionVerdict.NOT_ENOUGH_EXPERIENCE || !poor.spentNothing()) {
            helper.fail(Component.literal("aetherial extraction ignored an XP shortfall: " + refused));
        }

        TestPurse rich = new TestPurse(RICH, RICH);
        ExtractionVerdict allowed = AeExtraction.perform(level, altar, rich, sword, siphon);
        if (!allowed.allowed() || rich.experienceSpent() != ExtractionCost.experienceFor(1)) {
            helper.fail(Component.literal("aetherial extraction did not charge XP: " + allowed));
        }
        helper.succeed();
    }

    private static void refusesOverCap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);

        // Sharpness VI. Vanilla will not hand one out, and ItemStack.enchant writes the component directly --
        // which is the whole of section 7's "everything that sounds like a restriction is a generation gate".
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 6);

        // And something ordinary beside it, which is not decoration. With the over-cap level alone the item
        // has nothing takeable at all, so the verdict's "explain an item it can only refuse" branch answers --
        // and this case passed with its own gate deleted. It is covered separately below; this one is about
        // refusing a level the player actually ticked, so the item has to have something tickable on it.
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 2);

        ExtractionVerdict verdict = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (verdict != ExtractionVerdict.OVER_CAP_NEEDS_RITUAL) {
            helper.fail(Component.literal("an over-cap level came back as " + verdict));
        }
        if (sword.getEnchantments().size() != 2) {
            helper.fail(Component.literal("the refusal took something anyway"));
        }
        helper.succeed();
    }

    private static void refusesACurse(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);

        // Section 6's own operation, which does not exist yet. Letting ordinary extraction launder a curse into
        // the library would delete that design before it is written.
        ItemStack sword = enchanted(helper, Enchantments.BINDING_CURSE, 1);

        // Something takeable beside it, for the reason the over-cap case above gives at length: without it the
        // fallback branch answers and the gate under test could be deleted with this still passing.
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 2);

        ExtractionVerdict verdict = pullAll(level, altar, new TestPurse(RICH, RICH), sword);
        if (verdict != ExtractionVerdict.CURSED) {
            helper.fail(Component.literal("a curse came back as " + verdict));
        }
        helper.succeed();
    }

    private static void needsAStone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 0, 1);

        ExtractionVerdict verdict =
            pullAll(level, altar, new TestPurse(RICH, RICH), enchanted(helper, Enchantments.SHARPNESS, 3));
        if (verdict != ExtractionVerdict.NEEDS_UNBINDING_STONE) {
            helper.fail(Component.literal("a room with no Unbinding Stone came back as " + verdict));
        }
        helper.succeed();
    }

    private static void refusalIsFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // Shelves but no stone, so the refusal lands after the library has been asked about and before
        // anything is charged -- which is exactly the window a half-done implementation leaks in.
        AltarBlockEntity altar = room(helper, 0, 2);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 3);

        pullAll(level, altar, purse, sword);

        if (!purse.spentNothing()) {
            helper.fail(Component.literal("a refusal took " + purse.essenceSpent() + " essence and "
                + purse.experienceSpent() + " experience"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a refusal filed something anyway: " + altar.library(level)));
        }
        if (sword.getEnchantments().size() != 1) {
            helper.fail(Component.literal("a refusal stripped the sword anyway"));
        }
        helper.succeed();
    }

    /**
     * An item with nothing takeable on it at all is told <i>why</i>, not told it is empty.
     *
     * <p>The other branch, and the one the two cases above deliberately no longer reach. A cursed-only sword
     * arrives with nothing ticked — the screen will not let a curse be ticked — so without this the honest
     * answer would be lost behind "nothing on this to take", which is false in the way that matters.
     */
    private static void explainsWhatItCannotTake(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack sword = enchanted(helper, Enchantments.BINDING_CURSE, 1);

        // Nothing chosen, which is what a player looking at this screen can actually produce.
        ExtractionVerdict verdict = AeExtraction.perform(level, altar, new TestPurse(RICH, RICH), sword, List.of());
        if (verdict != ExtractionVerdict.CURSED) {
            helper.fail(Component.literal("a cursed-only item came back as " + verdict));
        }
        helper.succeed();
    }

    /**
     * Section 14's Unbinding Stone rule, in a world: the <b>count</b> is the batch size.
     *
     * <p>One stone and two enchantments ticked has to be a refusal, or the role's count means nothing and a
     * single stone unlocks everything — the same failure the Brazier's depth gate exists to avoid.
     */
    private static void batchIsCapped(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 2);

        ItemStack sword = enchanted(helper, Enchantments.SHARPNESS, 3);
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 2);

        TestPurse purse = new TestPurse(RICH, RICH);
        ExtractionVerdict both = pullAll(level, altar, purse, sword);
        if (both != ExtractionVerdict.TOO_MANY_CHOSEN) {
            helper.fail(Component.literal("one stone allowed two at once: " + both));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the over-large batch was charged for"));
        }

        // And one of the two goes through, so the case is about the cap rather than about the room being
        // broken. Which one is whichever the shared ordering puts first, which is the point of that ordering.
        List<AeExtraction.Candidate> one = List.of(AeExtraction.candidates(sword).getFirst());
        ExtractionVerdict single = AeExtraction.perform(level, altar, purse, sword, one);
        if (!single.allowed()) {
            helper.fail(Component.literal("one stone would not even pull one: " + single));
        }
        helper.succeed();
    }

    /** Pulls everything the item carries, which is what makes the batch cap visible when it applies. */
    private static ExtractionVerdict pullAll(ServerLevel level, AltarBlockEntity altar, Purse purse,
                                             ItemStack stack) {
        return AeExtraction.perform(level, altar, purse, stack, AeExtraction.candidates(stack));
    }

    /** A sword carrying one enchantment at a level, written straight to the component. */
    private static ItemStack enchanted(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, key), level);
        return sword;
    }

    private static AltarBlockEntity room(GameTestHelper helper, int stones, int shelves) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, AeBlocks.ALTAR.get());
        for (int i = 0; i < stones; i++) {
            helper.setBlock(at.offset(2 + i, 0, 0), AeBlocks.UNBINDING_STONE.get());
        }
        for (int i = 0; i < shelves; i++) {
            helper.setBlock(at.offset(0, 0, 2 + i), AeBlocks.SHELF.get());
        }
        BlockPos storagePos = at.offset(-2, 0, 0);
        helper.setBlock(storagePos, AeBlocks.BOOK_STORAGE.get());
        helper.getBlockEntity(storagePos, BookStorageBlockEntity.class).insert(new ItemStack(Items.BOOK, 16));

        // 26.2 takes the expected class: getBlockEntity(BlockPos, Class<T>), and throws rather than returning
        // null when it is not there. So there is nothing to null-check and nothing to fail() over.
        return helper.getBlockEntity(at, AltarBlockEntity.class);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
