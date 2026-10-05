package aetherial.enchant;

import java.util.function.DoubleSupplier;

import net.minecraft.server.level.ServerLevel;

/** Holds the extra-wool roll only; backlash keeps using its own shared dice. */
public final class AeShepherdDice {
    public static final DoubleSupplier NEVER = () -> 1.0;
    public static final DoubleSupplier ALWAYS = () -> 0.0;

    private static volatile DoubleSupplier held;

    private AeShepherdDice() {}

    public static DoubleSupplier of(ServerLevel level) {
        DoubleSupplier fixed = held;
        return fixed != null ? fixed : level.getRandom()::nextDouble;
    }

    public static void hold(DoubleSupplier rolls) {
        held = rolls;
    }

    public static DoubleSupplier heldRolls() {
        return held;
    }
}
