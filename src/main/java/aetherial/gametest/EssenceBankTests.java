package aetherial.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.essence.AeEssence;
import aetherial.essence.Essence;
import aetherial.registry.AeAttachments;

/**
 * Does the bank actually attach to a player?
 *
 * <p>The arithmetic is unit-tested and needs no world. What needs one is everything between {@link Essence} and
 * a person: that the attachment type is registered at all — {@code validateAttachmentType} throws for one that
 * is not, so a mod that forgot to attach the register to the mod bus fails here and nowhere else — that a
 * player who has never earned any reads as zero rather than throwing, and that a bank that was written reads
 * back through {@code AeEssence} rather than through the attachment directly.
 *
 * <p><b>The write path is deliberately not exercised through {@code AeEssence.gain} or
 * {@code AeEssence.spend}, and the reason is a 26.2 trap worth knowing.</b> Those take a {@code ServerPlayer}
 * so that a client-side write cannot compile, and the only server player a gametest can make —
 * {@code GameTestHelper.makeMockServerPlayer} — has a <b>null {@code connection}</b>. Writing a <i>synced</i>
 * attachment on one throws: {@code setData} reaches {@code AttachmentSync.syncUpdate}, which finds the player
 * itself in the recipient list and dereferences {@code player.connection} with no null check. The other
 * candidate, {@code makeMockServerPlayerInLevel}, is deprecated for removal and places a fake player into the
 * server's player list without ever taking it out again — which is precisely the kind of leak between tests
 * this suite has already been bitten by once. So the write half stays in the unit tests, where the rule that
 * matters (a refused payment takes nothing) is asserted on {@link Essence} itself.
 *
 * <p>Two things nothing here can cover, said plainly rather than implied: persistence across a save and
 * {@code copyOnDeath} across a respawn both need a real player through a real disconnect or death, and go back
 * to the user as test rows.
 */
public final class EssenceBankTests {
    private EssenceBankTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "essence_a_new_player_has_an_empty_bank", EssenceBankTests::newPlayerIsEmpty);
        AeGameTest.register(event, "essence_a_written_bank_reads_back", EssenceBankTests::writtenBankReadsBack);
    }

    /**
     * A player nothing has ever written to reads as zero.
     *
     * <p>This is the case that separates essence from integrity: an item with no pool must be distinguishable
     * from an item with an empty one, and a player with no bank must <i>not</i> be — they have a bank of zero.
     * It is also the test that fails outright if the attachment register was never attached to the mod bus,
     * which is the one registration mistake that produces no log line of its own.
     */
    private static void newPlayerIsEmpty(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        if (AeEssence.balance(player) != 0) {
            helper.fail(Component.literal("a player who has never earned any essence read as "
                + AeEssence.balance(player)));
        }
        if (!AeEssence.of(player).isEmpty()) {
            helper.fail(Component.literal("a fresh bank did not read as empty"));
        }
        // The gate every priced ritual will ask. An empty bank affording something is the failure that would
        // hand out free rituals rather than merely showing a wrong figure.
        if (AeEssence.canAfford(player, 1)) {
            helper.fail(Component.literal("an empty bank claimed it could afford a cost of 1"));
        }
        helper.succeed();
    }

    /**
     * What is in the attachment is what every surface reads.
     *
     * <p>Written through the holder rather than through {@code AeEssence.gain} for the reason in the class
     * javadoc. A plain mock player is safe to write to precisely because it is <i>not</i> a {@code ServerPlayer}
     * — the sync path finds nobody watching it and returns before it can touch a connection.
     */
    private static void writtenBankReadsBack(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);

        player.setData(AeAttachments.ESSENCE, new Essence(120));

        if (AeEssence.balance(player) != 120) {
            helper.fail(Component.literal("a bank of 120 read back as " + AeEssence.balance(player)));
        }
        if (!AeEssence.canAfford(player, 120)) {
            helper.fail(Component.literal("a bank of 120 claimed it could not afford exactly 120"));
        }
        if (AeEssence.canAfford(player, 121)) {
            helper.fail(Component.literal("a bank of 120 claimed it could afford 121"));
        }
        helper.succeed();
    }
}
