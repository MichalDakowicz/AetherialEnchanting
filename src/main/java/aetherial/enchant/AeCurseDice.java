package aetherial.enchant;

import java.util.function.DoubleSupplier;
import net.minecraft.server.level.ServerLevel;

/** Tests hold curse rolls independently from instability; a cursed item need not have backlash. */
public final class AeCurseDice {
    private static volatile DoubleSupplier held;
    private AeCurseDice() {}

    public static boolean triggers(ServerLevel level) {
        return triggers(level, CurseChance.CHANCE);
    }

    public static boolean triggers(ServerLevel level, double chance) {
        DoubleSupplier fixed = held;
        return CurseChance.triggers(fixed == null ? level.getRandom().nextDouble() : fixed.getAsDouble(), chance);
    }

    public static DoubleSupplier hold(DoubleSupplier rolls) {
        DoubleSupplier previous = held;
        held = rolls;
        return previous;
    }
}
