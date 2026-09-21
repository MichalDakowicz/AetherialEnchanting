package aetherial.menu;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;

import aetherial.registry.AeBlocks;
import aetherial.registry.AeMenus;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * The altar's screen, server side — which at present is section 2's <b>structure panel</b> and nothing else.
 *
 * <p>Section 2 calls that panel mandatory rather than a nicety, and gives the reason: free placement has no
 * "pattern complete" moment and obstruction dimming has no way for a player to reason about it unaided, so a
 * room the game understands and the player does not is the default outcome without it. It is also the half of
 * the feedback that in-world highlighting cannot give — <i>what do I not have yet</i>.
 *
 * <p><b>No slots.</b> Not even the player's inventory: there is nothing to put anywhere. The ritual surface of
 * section 3 — an item, a tome, a chosen enchantment and a commit — is not built, and cannot be until the tome
 * item and the cost exist. A row of inventory slots under a read-only panel would be furniture implying an
 * interaction that is not there.
 *
 * <p><b>The survey is a snapshot taken when the screen opened, and is not updated while it is open.</b> That is
 * a real limitation, stated rather than hidden: it is sent once through the menu's extra-data buffer, which
 * costs this mod no networking subsystem at all, where live updates would need a payload, a handler and a
 * resend cadence. A player who builds something and wants to see it counted closes the screen and opens it
 * again. When the ritual GUI arrives it will need that machinery anyway, and this panel should join it then.
 *
 * <p><b>The survey is rebuilt client-side rather than pre-formatted on the server</b>, so that
 * {@link RoomSurvey}'s own arithmetic — the diminishing curve, the storage rule, the refusal to answer the
 * wrong question for a role — is the single source of truth for both sides. Sending finished strings would
 * have meant the server deciding what the panel says, which is the arrangement where a display bug and a
 * gameplay bug become indistinguishable.
 */
public class AltarMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;

    private final RoomSurvey room;

    /** Server side: built from the altar's cached survey. */
    public AltarMenu(int containerId, Inventory inventory, ContainerLevelAccess access, RoomSurvey room) {
        super(AeMenus.ALTAR.get(), containerId);
        this.access = access;
        this.room = room;
    }

    /** Client side, through {@code IContainerFactory} — the buffer carries the snapshot and the position. */
    public AltarMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        this(containerId, inventory, levelAccessOf(inventory, buffer.readBlockPos()), readSurvey(buffer));
    }

    /** What the panel draws. Never null; an altar in a bare room answers zero to everything. */
    public RoomSurvey room() {
        return this.room;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(this.access, player, AeBlocks.ALTAR.get());
    }

    /**
     * Nothing to move: the menu has no slots.
     *
     * <p>Abstract on the superclass, so this is a required answer rather than an omission. Returning empty is
     * the correct one — shift-clicking in the player's inventory reaches this with an index into a slot list
     * that has nothing in it.
     */
    @Override
    public ItemStack quickMoveStack(Player player, int slotIndex) {
        return ItemStack.EMPTY;
    }

    /**
     * Writes a survey into the open buffer.
     *
     * <p>Kept here rather than on {@link RoomSurvey} because that class is game-free by rule — the arithmetic
     * has to unit-test without a game — and a stream codec is the most {@code net.minecraft} thing there is.
     *
     * <p>Roles go on the wire by <b>name</b>, not by ordinal. An ordinal is smaller and would make reordering
     * the enum a silent corruption of every open screen in a running game; the panel is opened by one player at
     * a time and the saving is a handful of bytes.
     */
    public static void writeSurvey(RegistryFriendlyByteBuf buffer, RoomSurvey survey) {
        buffer.writeVarInt(survey.tallies().size());
        survey.tallies().forEach((role, tally) -> {
            buffer.writeUtf(role.name());
            buffer.writeVarInt(tally.count());
            buffer.writeDouble(tally.effectiveCount());
        });
    }

    private static RoomSurvey readSurvey(RegistryFriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<ComponentRole, RoomSurvey.Tally> tallies = new EnumMap<>(ComponentRole.class);

        for (int i = 0; i < size; i++) {
            String name = buffer.readUtf();
            int count = buffer.readVarInt();
            double effective = buffer.readDouble();

            // A role this client does not know is skipped rather than thrown on. The two sides are the same
            // jar in every ordinary case, and the one case where they are not -- a server a version ahead --
            // should cost a missing line on a panel rather than a disconnect.
            for (ComponentRole role : ComponentRole.values()) {
                if (role.name().equals(name)) {
                    tallies.put(role, new RoomSurvey.Tally(count, effective));
                    break;
                }
            }
        }
        return new RoomSurvey(tallies);
    }

    private static ContainerLevelAccess levelAccessOf(Inventory inventory, BlockPos pos) {
        return ContainerLevelAccess.create(inventory.player.level(), pos);
    }
}
