package aetherial.enchant;

import java.util.Objects;

/**
 * The angle vanilla turns each projectile of a Multishot volley by, so that Landmark can draw one line per arrow
 * and each line where its arrow really goes.
 *
 * <p><b>Transcribed from {@code ProjectileWeaponItem.shoot}, float for float.</b> The weapon's
 * {@code projectile_spread} effects give a half-width, {@code maxAngle}; the {@code count} projectiles are spaced
 * evenly across twice that, the first in the middle when the count is odd and just off it when the count is even,
 * and then alternately to one side and the other, working outward. The expressions below are vanilla's own, in
 * vanilla's order of operations, because the gametests hold every predicted arrow to a real one to the last bit
 * and a reordered product need not round the same way. {@code LandmarkSpreadTest} holds this against a copy of the
 * vanilla loop.
 *
 * <p><b>The side alternates with the index</b>, where vanilla flips its {@code direction} once for every projectile
 * it actually fires and skips empty stacks without flipping. The two agree because nothing Landmark previews has an
 * empty entry: {@code ChargedProjectiles.ofNonEmpty} drops them from a crossbow's load, and {@code draw} only adds
 * what it drew to a bow's.
 *
 * <p>What the angle <i>means</i> is the weapon's business, and the two differ: a bow adds it to the shooter's
 * yaw, a crossbow turns its view vector about the shooter's own up vector. {@link LandmarkPrediction} applies each.
 *
 * <p>Game-free, so the one piece of Multishot arithmetic that is ours to get wrong has a unit test.
 */
public final class LandmarkSpread {
    private LandmarkSpread() {}

    /**
     * The angle, in degrees, that {@code ProjectileWeaponItem.shoot} passes to {@code shootProjectile} for the
     * projectile at {@code index} of {@code count}.
     *
     * @param maxAngle what the weapon's spread effects come to, already clamped at zero as
     *                 {@code processProjectileSpread} clamps it
     */
    public static float angle(int index, int count, float maxAngle) {
        Objects.checkIndex(index, count);
        float angleStep = count == 1 ? 0.0F : 2.0F * maxAngle / (count - 1);
        float angleOffset = (count - 1) % 2 * angleStep / 2.0F;
        float direction = index % 2 == 0 ? 1.0F : -1.0F;
        return angleOffset + direction * ((index + 1) / 2) * angleStep;
    }
}
