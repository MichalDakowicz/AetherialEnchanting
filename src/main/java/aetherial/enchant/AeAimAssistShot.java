package aetherial.enchant;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.world.entity.player.Player;

/** Passes a shot's one backlash result from ArrowLooseEvent to its arrow spawn hook. */
public final class AeAimAssistShot {
    private static final Map<Player, Result> RESULTS = new WeakHashMap<>();

    private AeAimAssistShot() {}

    public static void record(Player shooter, long tick, boolean lockFailed) {
        // ArrowLooseEvent precedes every bow or crossbow volley; later shots replace stale outcomes.
        RESULTS.put(shooter, new Result(tick, lockFailed));
    }

    public static boolean lockFailed(Player shooter, long tick) {
        Result result = RESULTS.get(shooter);
        return result != null && result.tick() == tick && result.lockFailed();
    }

    private record Result(long tick, boolean lockFailed) {}
}
