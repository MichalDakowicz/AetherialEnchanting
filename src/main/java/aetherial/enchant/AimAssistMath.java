package aetherial.enchant;

/** The aim cone and bounded turn, kept separate from entities so their limits can be tested exactly. */
public final class AimAssistMath {
    public static final int MAX_LEVEL = 3;
    public static final double RANGE = 32.0;

    private AimAssistMath() {}

    public static double coneDegrees(int level) {
        return 4.0 * Math.clamp(level, 0, MAX_LEVEL);
    }

    public static double turnDegrees(int level) {
        return 2.0 * Math.clamp(level, 0, MAX_LEVEL);
    }

    public static double range(int powerLevel) {
        return RANGE + 4.0 * Math.max(0, powerLevel);
    }

    public static boolean insideCone(double dot, int level) {
        return level > 0 && dot >= Math.cos(Math.toRadians(coneDegrees(level)));
    }

    /** Apply one volley-wide angular error to each arrow's own trajectory, preserving Multishot spread. */
    public static Direction deviate(Direction velocity, double yawDegrees, double pitchDegrees) {
        double speed = velocity.length();
        if (speed < 1.0E-8) return velocity;
        double yaw = Math.atan2(-velocity.x(), velocity.z()) + Math.toRadians(yawDegrees);
        double pitch = Math.atan2(-velocity.y(), Math.hypot(velocity.x(), velocity.z()))
            + Math.toRadians(pitchDegrees);
        return new Direction(-Math.sin(yaw) * Math.cos(pitch) * speed,
            -Math.sin(pitch) * speed, Math.cos(yaw) * Math.cos(pitch) * speed);
    }

    public static Direction turn(Direction velocity, Direction desired, int level) {
        return turn(velocity, desired, turnDegrees(level));
    }

    public static Direction turn(Direction velocity, Direction desired, double maxDegrees) {
        double speed = velocity.length();
        double targetLength = desired.length();
        if (maxDegrees <= 0.0 || speed < 1.0E-8 || targetLength < 1.0E-8) {
            return velocity;
        }

        Direction from = velocity.scale(1.0 / speed);
        Direction to = desired.scale(1.0 / targetLength);
        double dot = Math.clamp(from.dot(to), -1.0, 1.0);
        double angle = Math.acos(dot);
        double limit = Math.toRadians(maxDegrees);
        if (angle <= limit) {
            return to.scale(speed);
        }

        Direction sideways = to.subtract(from.scale(dot));
        if (sideways.length() < 1.0E-8) {
            // A target passing exactly behind an arrow still needs a stable turn direction.
            sideways = Math.abs(from.y()) < 0.9
                ? new Direction(0.0, 1.0, 0.0).subtract(from.scale(from.y()))
                : new Direction(1.0, 0.0, 0.0).subtract(from.scale(from.x()));
        }
        Direction perpendicular = sideways.scale(1.0 / sideways.length());
        return from.scale(Math.cos(limit) * speed).add(perpendicular.scale(Math.sin(limit) * speed));
    }

    public record Direction(double x, double y, double z) {
        public double length() {
            return Math.sqrt(this.dot(this));
        }

        public double dot(Direction other) {
            return this.x * other.x + this.y * other.y + this.z * other.z;
        }

        public Direction scale(double factor) {
            return new Direction(this.x * factor, this.y * factor, this.z * factor);
        }

        public Direction add(Direction other) {
            return new Direction(this.x + other.x, this.y + other.y, this.z + other.z);
        }

        public Direction subtract(Direction other) {
            return new Direction(this.x - other.x, this.y - other.y, this.z - other.z);
        }
    }
}
