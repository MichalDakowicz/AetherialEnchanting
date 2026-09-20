package aetherial.structure;

import java.util.EnumMap;
import java.util.Map;

/**
 * What one scan of a room found: how many of each component, and how much they are worth after dimming.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. A survey is a handful of
 * numbers, and keeping it game-free means the GUI panel of section 2, the capability gates and their tests can
 * all hold one without a world.
 *
 * <p><b>Immutable, and built once per scan.</b> Section 2 requires that the radius scan never runs per tick —
 * the aggregate is cached and recomputed only when a block inside the radius changes — so what the rest of the
 * mod passes around is this, not a live view of the world. A mutable survey would invite exactly the per-tick
 * recount the spec forbids.
 *
 * <p><b>Count and effective count are both kept, and they answer different questions.</b> The count is how many
 * blocks are there, which is what a player sees and what storage is measured in; the effective count is what
 * they are worth after obstruction, which is what power is measured in. Section 2 is explicit that dimming is a
 * rule about power and not about storage, so collapsing the two into one number would make one of the two
 * answers wrong whichever number was kept.
 */
public record RoomSurvey(Map<ComponentRole, Tally> tallies) {
    /**
     * One role's contribution to a room.
     *
     * @param count         how many blocks fill this role, dimmed or not. What a player counts by looking.
     * @param effectiveCount the same components after obstruction, summed. Meaningless for a role on the
     *                       capacity curve, which is why {@link RoomSurvey#strength} refuses to use it there.
     */
    public record Tally(int count, double effectiveCount) {
        static final Tally NONE = new Tally(0, 0.0);
    }

    /** Defensive copy, because a survey is cached and handed to surfaces that must not be able to edit it. */
    public RoomSurvey {
        tallies = Map.copyOf(tallies);
    }

    /** An empty room: no altar built, or a scan that found nothing. Every query answers zero. */
    public static RoomSurvey empty() {
        return new RoomSurvey(Map.of());
    }

    public static Builder builder() {
        return new Builder();
    }

    private Tally tally(ComponentRole role) {
        return this.tallies.getOrDefault(role, Tally.NONE);
    }

    /** How many blocks fill this role. Undimmed — this is the number a player gets by counting. */
    public int count(ComponentRole role) {
        return this.tally(role).count();
    }

    /** Whether the room has any of this role at all. The capability gates of section 2 start here. */
    public boolean has(ComponentRole role) {
        return this.count(role) > 0;
    }

    /** What this role's components are worth after obstruction. Only meaningful on a dimmed role. */
    public double effectiveCount(ComponentRole role) {
        return this.tally(role).effectiveCount();
    }

    /**
     * This role's power, on the diminishing curve.
     *
     * <p><b>Refuses a role on the capacity curve rather than answering.</b> A shelf's contribution is not a
     * quantity this curve describes, and returning some number anyway is how a caller ends up quietly asking
     * for the diminishing value of a library. {@link ComponentRole.Contribution} already forces the choice to
     * be visible; this is where it stays visible at runtime.
     */
    public double strength(ComponentRole role) {
        requireNot(role, ComponentRole.Contribution.CAPACITY, "strength");
        return StructureCurve.strength(this.effectiveCount(role));
    }

    /** The whole steps this role's power has earned — levels past the cap, enchantments off per ritual. */
    public int steps(ComponentRole role) {
        requireNot(role, ComponentRole.Contribution.CAPACITY, "steps");
        return StructureCurve.steps(this.effectiveCount(role));
    }

    /** What one more clear component of this role would add, for the GUI panel's "what this contributes" line. */
    public double marginal(ComponentRole role) {
        requireNot(role, ComponentRole.Contribution.CAPACITY, "marginal");
        return StructureCurve.marginal(this.effectiveCount(role));
    }

    /**
     * This role's storage capacity: linear in whole components, and never dimmed.
     *
     * <p>Takes the count rather than the effective count, which is the whole of section 14's rule. A library
     * whose size changed because somebody put a torch in front of a shelf would be incomprehensible, and
     * "your library shrank and some books are inaccessible" has no good reading.
     */
    public int capacity(ComponentRole role, int perComponent) {
        if (role.contribution() != ComponentRole.Contribution.CAPACITY) {
            throw new IllegalArgumentException(
                "capacity asked of " + role + ", which is on the " + role.contribution() + " curve");
        }
        return StructureCurve.capacity(this.count(role), perComponent);
    }

    private static void requireNot(ComponentRole role, ComponentRole.Contribution refused, String what) {
        if (role.contribution() == refused) {
            throw new IllegalArgumentException(
                what + " asked of " + role + ", which is on the " + refused + " curve and is never dimmed");
        }
    }

    /** Accumulates one scan. Not thread-safe, and not meant to outlive the scan that fills it. */
    public static final class Builder {
        private final Map<ComponentRole, Integer> counts = new EnumMap<>(ComponentRole.class);
        private final Map<ComponentRole, Double> weights = new EnumMap<>(ComponentRole.class);

        private Builder() {}

        /**
         * Records one component found at one place, with how clear the line to it was.
         *
         * <p><b>The clearness is ignored for a role on the capacity curve</b>, rather than the caller being
         * expected to remember not to measure it. The scan does not have to know which roles are dimmed — it
         * measures everything and hands the number over, and the rule about what to do with it lives here, once,
         * beside {@link ComponentRole#isDimmedByObstruction}.
         */
        public Builder add(ComponentRole role, double clearness) {
            this.counts.merge(role, 1, Integer::sum);
            double weight = role.isDimmedByObstruction() ? StructureCurve.weigh(clearness) : 1.0;
            this.weights.merge(role, weight, Double::sum);
            return this;
        }

        public RoomSurvey build() {
            Map<ComponentRole, Tally> tallies = new EnumMap<>(ComponentRole.class);
            this.counts.forEach((role, count) ->
                tallies.put(role, new Tally(count, this.weights.getOrDefault(role, 0.0))));
            return new RoomSurvey(tallies);
        }
    }
}
