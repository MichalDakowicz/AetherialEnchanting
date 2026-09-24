package aetherial.gametest;

import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.curse.AeCurseLock;
import aetherial.curse.AeCurseRemoval;
import aetherial.curse.CurseFate;
import aetherial.curse.CurseRemoval;
import aetherial.curse.CurseVerdict;
import aetherial.extract.AeExtraction;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;
import aetherial.ritual.AeRitualDice;

/**
 * Section 6's forced curse removal, in a running world.
 *
 * <p>The odds and the precedence are unit-tested and need no game. What these answer is the part no arithmetic
 * can see: that a curse vanilla's grindstone would leave behind actually comes off, that <b>moved</b> and
 * <b>destroyed</b> genuinely differ in what reaches the shelves, and — the case this suite exists for — that a
 * <b>locked curse stays locked</b>, refused by name for ever after.
 *
 * <p><b>The coin is forced, and the lock needs two rolls held at once.</b> {@code AeCurseRemoval} rolls to fail
 * and then, only on a failure, rolls to lock; both go through {@code AeRitualDice}, so {@code ALWAYS_FAILS}
 * produces a lock and {@code NEVER_FAILS} produces a success. There is deliberately no seam that can force a
 * failure <i>without</i> a lock, because that would be a third supplier existing only for a test — so the
 * ordinary-failure case reads the result rather than dictating it, and asserts what is true of both failures.
 * Everything restores <b>what was held before</b> rather than releasing, which is the discipline
 * {@code BacklashRollTests} established.
 */
public final class CurseRemovalTests {
    /** Comfortably more than any case here stakes, so a failure reads as a difference and not as a floor. */
    private static final int RICH = 100_000;

    private CurseRemovalTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "curse_purge_moves_the_curse_to_the_shelf", CurseRemovalTests::moves);
        AeGameTest.register(event, "curse_purge_can_destroy_instead_of_moving", CurseRemovalTests::destroys);
        AeGameTest.register(event, "curse_purge_can_mint_the_curse_onto_a_book", CurseRemovalTests::mints);
        AeGameTest.register(event, "curse_purge_to_a_book_needs_no_library", CurseRemovalTests::booksNeedNoShelf);
        AeGameTest.register(event, "curse_purge_charges_and_keeps_the_price_on_failure",
            CurseRemovalTests::failureKeepsThePrice);
        AeGameTest.register(event, "curse_purge_can_lock_the_curse_on_for_good", CurseRemovalTests::locks);
        AeGameTest.register(event, "curse_purge_refuses_a_locked_curse_for_ever", CurseRemovalTests::refusesLocked);
        AeGameTest.register(event, "curse_purge_needs_a_warding_obelisk", CurseRemovalTests::needsAnObelisk);
        AeGameTest.register(event, "curse_purge_refuses_a_mixed_selection", CurseRemovalTests::refusesMixed);
        AeGameTest.register(event, "curse_purge_refusal_is_free", CurseRemovalTests::refusalIsFree);
    }

    /** The gap vanilla leaves: a grindstone strips everything and leaves the curse. This does the opposite. */
    private static void moves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_LIBRARY);
        if (!result.verdict().allowed()) {
            helper.fail(Component.literal("the altar refused the purge: " + result.verdict()));
        }
        if (!result.succeeded()) {
            helper.fail(Component.literal("the held coin let the purge fail"));
        }

        if (!helmet.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("the curse is still on the helmet"));
        }

        // Conservation, which is section 6's own rule: things are relocated rather than annihilated.
        if (altar.library(level).count(new LibraryEntry("minecraft:binding_curse", 1)) != 1) {
            helper.fail(Component.literal("the shelf did not receive the curse: " + altar.library(level)));
        }
        helper.succeed();
    }

    /**
     * The other fate, and the case that makes the pair mean something.
     *
     * <p>A destroyed curse leaves the item exactly as a moved one does, so the <i>only</i> observable
     * difference is what reaches the shelves. Without this case the fate would be a parameter nothing read.
     */
    private static void destroys(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.DESTROYED);
        if (!result.succeeded()) {
            helper.fail(Component.literal("a destroying purge did not go through: " + result.verdict()));
        }
        if (!helmet.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("the curse is still on the helmet"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a destroyed curse was filed anyway: " + altar.library(level)));
        }
        // Emptied, and still an item that can take enchantments -- see AeItemEnchantments for the marker the
        // old removal left, which made an emptied helmet un-enchantable for good.
        if (!net.minecraft.world.item.enchantment.EnchantmentHelper.canStoreEnchantments(helmet)) {
            helper.fail(Component.literal("purging the last curse left the helmet unable to hold enchantments"));
        }
        helper.succeed();
    }

    /**
     * The third fate, and the one the user asked for: the curse comes off <b>onto a book in your hands</b>.
     *
     * <p>Section 6's own sentence — the player is then holding a cursed book to bury, sell or put on something
     * they do not care about — and section 4's transport format. It needs <b>no item of this mod's own</b>,
     * which an earlier note in this repo got wrong: vanilla's enchanted book carries any enchantment in
     * {@code STORED_ENCHANTMENTS}, and {@code EnchantmentHelper.createBook} mints one.
     *
     * <p><b>The stored component is the assertion, not the enchantment component</b>, and that is the whole
     * point of the case. A curse written to {@code ENCHANTMENTS} on a book would be a book that curses whoever
     * carries it, which is the opposite of cargo — and it would look identical in a creative-mode screenshot.
     */
    private static void mints(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_BOOK);
        if (!result.succeeded()) {
            helper.fail(Component.literal("a minting purge did not go through: " + result.verdict()));
        }
        if (!helmet.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("the curse is still on the helmet"));
        }

        ItemStack book = result.minted();
        if (book.isEmpty() || !book.is(Items.ENCHANTED_BOOK)) {
            helper.fail(Component.literal("no book came back: " + book));
        }
        if (book.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)
                .getLevel(holder(helper, Enchantments.BINDING_CURSE)) != 1) {
            helper.fail(Component.literal("the book does not carry the curse as cargo: "
                + book.getComponents()));
        }
        if (!book.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()) {
            helper.fail(Component.literal("the book was enchanted rather than loaded -- it would curse its holder"));
        }
        if (altar.blankBooks(level) != 15) {
            helper.fail(Component.literal("minting the curse did not consume one ordinary book"));
        }

        // Nothing reached the shelves. Minting and filing are alternatives, not a pair.
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a minted curse was filed as well: " + altar.library(level)));
        }
        helper.succeed();
    }

    /**
     * The fate that still works in a room with no library at all.
     *
     * <p>This is what makes the three-way choice worth having rather than a flavour setting: a player who has
     * built an Obelisk and no shelves can still get a curse off their gear. A verdict that gated every fate on
     * shelf space would have made the Warding Obelisk useless without the Aetherial Shelf, which section 14
     * never says.
     */
    private static void booksNeedNoShelf(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 0);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result filing =
            purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_LIBRARY);
        if (filing.verdict() != CurseVerdict.LIBRARY_FULL) {
            helper.fail(Component.literal("filing into a shelfless room came back as " + filing.verdict()));
        }

        AeCurseRemoval.Result booking =
            purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_BOOK);
        if (!booking.succeeded()) {
            helper.fail(Component.literal("minting in a shelfless room came back as " + booking.verdict()));
        }
        helper.succeed();
    }

    /**
     * Section 6, following section 5: resources are lost, the item is not.
     *
     * <p>The forced coin makes this a locking failure as well as an ordinary one — see the class javadoc for
     * why there is no seam that separates them — so what is asserted is what holds for <b>every</b> failure:
     * the price is gone, the curse is still there, and nothing reached the shelves.
     */
    private static void failureKeepsThePrice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = forcing(AeRitualDice.ALWAYS_FAILS,
            () -> purge(level, altar, purse, helmet, CurseFate.TO_LIBRARY));

        if (!result.ran()) {
            helper.fail(Component.literal("the purge never ran: " + result.verdict()));
        }
        if (result.succeeded()) {
            helper.fail(Component.literal("the forced coin did not reach the roll"));
        }
        if (purse.essenceSpent() != CurseRemoval.ESSENCE) {
            helper.fail(Component.literal("a failed purge refunded: " + purse.essenceSpent() + " essence spent"));
        }
        if (helmet.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("a failed purge took the curse anyway"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a failed purge filed it anyway: " + altar.library(level)));
        }
        helper.succeed();
    }

    /** The harshest outcome in the mod, and it has to actually be written to the stack. */
    private static void locks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = forcing(AeRitualDice.ALWAYS_FAILS,
            () -> purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_LIBRARY));

        if (!result.locked()) {
            helper.fail(Component.literal("the second forced roll did not lock the curse"));
        }
        if (!AeCurseLock.isLocked(helmet, holder(helper, Enchantments.BINDING_CURSE))) {
            helper.fail(Component.literal("the lock was reported but not written to the stack"));
        }

        // Only the curse that was pulled. An item can carry several and each is its own ritual, so a lock that
        // condemned everything would be several times the punishment section 6 describes.
        if (AeCurseLock.locked(helmet).size() != 1) {
            helper.fail(Component.literal("the lock reached more than the curse that was pulled: "
                + AeCurseLock.locked(helmet)));
        }
        helper.succeed();
    }

    /**
     * <b>For ever</b> is the word section 6 uses, so the second attempt is the assertion.
     *
     * <p>The room is deliberately generous — four Obelisks and a rich purse — because the sentence under test is
     * that <i>nothing</i> changes it. A case run in a bare room would pass with the whole lock forgotten.
     */
    private static void refusesLocked(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 4, 2);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        forcing(AeRitualDice.ALWAYS_FAILS,
            () -> purge(level, altar, new TestPurse(RICH, RICH), helmet, CurseFate.TO_LIBRARY));
        if (!AeCurseLock.isLocked(helmet, holder(helper, Enchantments.BINDING_CURSE))) {
            helper.fail(Component.literal("the setup did not lock the curse"));
        }

        TestPurse purse = new TestPurse(RICH, RICH);
        AeCurseRemoval.Result again = purge(level, altar, purse, helmet, CurseFate.TO_LIBRARY);
        if (again.verdict() != CurseVerdict.LOCKED) {
            helper.fail(Component.literal("a locked curse came back as " + again.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the altar charged for a ritual it can never perform"));
        }
        helper.succeed();
    }

    private static void needsAnObelisk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 0, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        AeCurseRemoval.Result result =
            purge(level, altar, purse, cursed(helper, Enchantments.BINDING_CURSE), CurseFate.TO_LIBRARY);
        if (result.verdict() != CurseVerdict.NEEDS_WARDING_OBELISK) {
            helper.fail(Component.literal("a room with no Obelisk came back as " + result.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the refused purge was charged for"));
        }
        helper.succeed();
    }

    private static void refusesMixed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = room(helper, 1, 1);
        TestPurse purse = new TestPurse(RICH, RICH);

        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);
        helmet.enchant(holder(helper, Enchantments.UNBREAKING), 2);

        // Every candidate, not AeCurseRemoval.candidates -- which filters to the curses and so cannot produce a
        // mixed selection at all. OverCapRitualTests made exactly this mistake and the falsification caught it.
        List<AeExtraction.Candidate> mixed = AeExtraction.candidates(helmet);

        AeCurseRemoval.Result result =
            AeCurseRemoval.perform(level, altar, purse, helmet, mixed, CurseFate.TO_LIBRARY);
        if (result.verdict() != CurseVerdict.NOT_A_CURSE) {
            helper.fail(Component.literal("a mixed selection came back as " + result.verdict()));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("the mixed selection was charged for"));
        }
        helper.succeed();
    }

    /** The property worth the most, and the one every operation on this panel is guarded for. */
    private static void refusalIsFree(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        // Shelves but no Obelisk, so the refusal lands after the library has been asked about and before
        // anything is staked -- exactly the window a half-done implementation leaks in.
        AltarBlockEntity altar = room(helper, 0, 2);
        TestPurse purse = new TestPurse(RICH, RICH);
        ItemStack helmet = cursed(helper, Enchantments.BINDING_CURSE);

        AeCurseRemoval.Result result = purge(level, altar, purse, helmet, CurseFate.TO_LIBRARY);
        if (result.ran()) {
            helper.fail(Component.literal("a refused purge rolled anyway"));
        }
        if (!purse.spentNothing()) {
            helper.fail(Component.literal("a refusal took " + purse.essenceSpent() + " essence and "
                + purse.experienceSpent() + " experience"));
        }
        if (!altar.library(level).isEmpty()) {
            helper.fail(Component.literal("a refusal filed something anyway: " + altar.library(level)));
        }
        if (helmet.getEnchantments().isEmpty()) {
            helper.fail(Component.literal("a refusal stripped the helmet anyway"));
        }
        if (!AeCurseLock.locked(helmet).isEmpty()) {
            helper.fail(Component.literal("a refusal locked the curse anyway"));
        }
        helper.succeed();
    }

    /**
     * Runs a body with the ritual coin held, restoring <b>what was there before</b> rather than releasing.
     *
     * <p>{@code AeGameTests} holds {@code NEVER_FAILS} underneath, and a release would hand every case after
     * this one back to the live random — which is the bug {@code AeBacklashDice} exists to document.
     */
    private static AeCurseRemoval.Result forcing(DoubleSupplier coin,
                                                 Supplier<AeCurseRemoval.Result> body) {
        DoubleSupplier before = AeRitualDice.heldRolls();
        try {
            AeRitualDice.hold(coin);
            return body.get();
        } finally {
            AeRitualDice.hold(before);
        }
    }

    /** Purges every curse the item carries, which is what makes the one-at-a-time rule visible. */
    private static AeCurseRemoval.Result purge(ServerLevel level, AltarBlockEntity altar, TestPurse purse,
                                               ItemStack stack, CurseFate fate) {
        return AeCurseRemoval.perform(level, altar, purse, stack, AeCurseRemoval.candidates(stack), fate);
    }

    /** A helmet carrying one curse, written straight to the component. */
    private static ItemStack cursed(GameTestHelper helper, ResourceKey<Enchantment> key) {
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(holder(helper, key), 1);
        return helmet;
    }

    private static AltarBlockEntity room(GameTestHelper helper, int obelisks, int shelves) {
        BlockPos at = new BlockPos(1, 1, 1);
        helper.setBlock(at, AeBlocks.ALTAR.get());
        for (int i = 0; i < obelisks; i++) {
            helper.setBlock(at.offset(2 + i, 0, 0), AeBlocks.WARDING_OBELISK.get());
        }
        for (int i = 0; i < shelves; i++) {
            helper.setBlock(at.offset(0, 0, 2 + i), AeBlocks.SHELF.get());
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
