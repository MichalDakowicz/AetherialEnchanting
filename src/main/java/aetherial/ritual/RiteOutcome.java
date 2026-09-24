package aetherial.ritual;

import java.util.List;

import net.minecraft.world.item.ItemStack;

/**
 * How a ritual that ran to its end came out.
 *
 * @param ending     which of the three results it was. {@link Ending#LOCKED} is section 6's harshest outcome and
 *                   is its own value so the world can show it as something worse than a failure.
 * @param handOver   what the ritual made that belongs to the player — transport books, a minted curse. Never the
 *                   worked item, which stays in the altar.
 * @param messageKey the action-bar line.
 */
public record RiteOutcome(Ending ending, List<ItemStack> handOver, String messageKey) {
    public enum Ending {
        SUCCEEDED,
        FAILED,
        LOCKED
    }

    public RiteOutcome {
        handOver = List.copyOf(handOver);
    }

    public static RiteOutcome succeeded(String messageKey, List<ItemStack> handOver) {
        return new RiteOutcome(Ending.SUCCEEDED, handOver, messageKey);
    }

    public static RiteOutcome failed(String messageKey) {
        return new RiteOutcome(Ending.FAILED, List.of(), messageKey);
    }

    public static RiteOutcome locked(String messageKey) {
        return new RiteOutcome(Ending.LOCKED, List.of(), messageKey);
    }
}
