package aetherial.gametest;

import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.menu.AltarMenu;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Does the survey survive the trip to the client?
 *
 * <p>The structure panel is drawn from a {@link RoomSurvey} rebuilt on the client out of the menu's extra-data
 * buffer. If the two halves of that ever disagree the failure is <b>a panel quietly showing the wrong room</b>
 * — no exception, no log line, just numbers a player would take at face value and build against. That is worth
 * a test even though the encoding is six lines.
 *
 * <p>Here rather than in a unit test because {@code RegistryFriendlyByteBuf} needs a registry access, and a
 * running server is the honest way to get one.
 */
public final class AltarMenuTests {
    /** Not a round number and not zero, so a mis-read field is a visibly wrong answer rather than a likely one. */
    private static final int LIBRARY_SIZE = 37;

    private AltarMenuTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "altar_menu_survey_survives_the_wire", AltarMenuTests::surveyRoundTrips);
        AeGameTest.register(event, "altar_menu_empty_survey_survives_the_wire", AltarMenuTests::emptyRoundTrips);
    }

    /** Counts and dimmed figures both come back, for every role the mod has. */
    private static void surveyRoundTrips(GameTestHelper helper) {
        RoomSurvey.Builder builder = RoomSurvey.builder();

        // A different clearness per role, so a swapped pair of entries is a failure rather than a coincidence.
        // Two components for each, one of them partly walled in, which is the case the panel exists to show.
        for (ComponentRole role : ComponentRole.values()) {
            builder.add(role, 1.0);
            builder.add(role, 0.5);
        }
        RoomSurvey sent = builder.build();

        RoomSurvey received = roundTrip(helper, sent);

        for (ComponentRole role : ComponentRole.values()) {
            if (received.count(role) != sent.count(role)) {
                helper.fail(Component.literal(role + " count came back as " + received.count(role)
                    + " rather than " + sent.count(role)));
            }

            // Compared exactly: both sides are the same double, written and read as eight bytes. A tolerance
            // here would hide precisely the encoding bug this test is for.
            if (received.effectiveCount(role) != sent.effectiveCount(role)) {
                helper.fail(Component.literal(role + " effective count came back as "
                    + received.effectiveCount(role) + " rather than " + sent.effectiveCount(role)));
            }
        }
        helper.succeed();
    }

    /**
     * The common case in play, and the one an encoder is most likely to get wrong: a bare altar.
     *
     * <p>An empty survey writes no entries at all, so this is the case where a length prefix written or read in
     * the wrong order would desynchronise the buffer rather than merely produce wrong numbers.
     */
    private static void emptyRoundTrips(GameTestHelper helper) {
        RoomSurvey received = roundTrip(helper, RoomSurvey.empty());

        for (ComponentRole role : ComponentRole.values()) {
            if (received.count(role) != 0) {
                helper.fail(Component.literal("an empty room came back with " + received.count(role)
                    + " of " + role));
            }
        }
        helper.succeed();
    }

    /**
     * Writes a survey and reads it back through the menu's own client constructor.
     *
     * <p>Goes through {@code AltarMenu} rather than calling a decoder directly, because the thing being tested
     * is that the block's write and the menu's read agree — and the read is private, as it should be. The
     * block position in front of it is part of that contract: the client constructor reads it first, so a write
     * that forgot it would shift every field after.
     */
    private static RoomSurvey roundTrip(GameTestHelper helper, RoomSurvey survey) {
        RegistryFriendlyByteBuf buffer =
            new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());

        buffer.writeBlockPos(helper.absolutePos(BlockPos.ZERO));
        AltarMenu.writeSurvey(buffer, survey);

        // The library's used count rides after the survey. A distinctive value rather than zero, so that a
        // reader which fell out of step with the writer produces a wrong number here instead of a plausible
        // one -- this field is the whole reason the buffer is worth a test a second time.
        buffer.writeVarInt(LIBRARY_SIZE);
        AltarMenu.writeInscriptionSnapshot(buffer, null);

        AltarMenu menu = new AltarMenu(0, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), buffer);
        if (menu.librarySize() != LIBRARY_SIZE) {
            helper.fail(Component.literal("the library size came back as " + menu.librarySize()
                + " rather than " + LIBRARY_SIZE));
        }
        return menu.room();
    }
}
