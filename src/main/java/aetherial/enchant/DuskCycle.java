package aetherial.enchant;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/** Equipment time sets cadence; the world clock selects repair or wear. */
public final class DuskCycle {
    public static final int INTERVAL = 20;
    private DuskCycle() {}

    public static boolean day(long clockTime) {
        return Math.floorMod(clockTime, 24000) < 12000;
    }

    /**
     * Separate stack identities prevent a newly equipped item from borrowing another item's partial second.
     * Transient counters avoid saving an idle inventory item's old deadline or tying startup to world age.
     */
    public static final class Equipped {
        private final Map<Object, Integer> ticks = new IdentityHashMap<>();

        public boolean tick(Object stack) {
            int next = this.ticks.getOrDefault(stack, 0) + 1;
            boolean due = next >= INTERVAL;
            this.ticks.put(stack, due ? 0 : next);
            return due;
        }

        public void retain(Set<?> equipped) {
            this.ticks.keySet().retainAll(equipped);
        }
    }
}
