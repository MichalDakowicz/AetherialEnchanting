package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import aetherial.integrity.AeIntegrity;

/**
 * Section 7's consequences, done to a player in a world.
 *
 * <p>The half of a backlash {@link AeBacklashRoll} deliberately does not own. The roll decides <i>whether</i>
 * and <i>which</i>; this decides what that looks like. Keeping them apart is what lets the roll be unit-tested
 * and lets a gametest force a consequence without also forcing a roll.
 *
 * <p><b>Server side, always.</b> Every method here takes a {@link ServerLevel} rather than a {@code Level} so
 * that a client-side call is a compile error rather than a desync found in testing.
 *
 * <p><b>The numbers in this file are provisional</b>, in the same sense as {@link BacklashChance}'s — nothing
 * in the spec's table gives a magnitude, only a consequence. They are gathered at the top rather than written
 * where they are used, so a tuning pass is one file.
 */
public final class BacklashEffects {
    /**
     * Seconds of fire for Fire Aspect's backlash, as ticks.
     *
     * <p>Shorter than the four seconds per level Fire Aspect itself inflicts. The backlash is meant to be
     * alarming and survivable, and setting a player alight for as long as they set a zombie alight would be a
     * death sentence at the moment they are already losing a fight.
     */
    public static final int IGNITE_TICKS = 3 * 20;

    /** Strength of the self-launch for Knockback's backlash. Vanilla's own knockback strength per level. */
    public static final double LAUNCH_POWER = 0.5;

    /** Duration of Efficiency's mining fatigue, in ticks. Long enough to be felt, short enough to shrug off. */
    public static final int FATIGUE_TICKS = 5 * 20;

    /** Amplifier of that fatigue. Level I — the backlash is a stumble, not a curse. */
    public static final int FATIGUE_AMPLIFIER = 0;

    /**
     * Extra damage the wearer takes when Thorns turns inward, near the top of vanilla's own thorns range.
     *
     * <p>Vanilla's {@code thorns.json} rolls 1 to 5, so this sits just under the worst the enchantment does to
     * somebody else. An earlier comment here called it the top of that range, which was simply wrong.
     *
     * <p>Provisional, like everything else here. It is the inward half of section 7's row; the outward half —
     * vanilla not also firing the retaliation off the same piece — is {@link AeThornsSuppression}, without
     * which this constant would be a bonus rather than a backlash.
     */
    public static final float THORNS_INWARD_DAMAGE = 4.0F;

    /**
     * How long the tool is unusable after a mining slip, in ticks.
     *
     * <p>This is the <b>tempo</b> half of section 8's fizzle, made concrete for mining. A cancelled block break
     * on its own costs almost nothing — the player simply holds the button down again — so without a delay the
     * mining backlash would be the one consequence in the table a player could ignore.
     */
    public static final int SLIP_COOLDOWN_TICKS = 15;

    private BacklashEffects() {}

    /**
     * Applies one firing's consequence to the player who caused it.
     *
     * <p>Consequences that are <i>the absence of something</i> rather than an event — Protection's unreduced
     * hit, Fortune and Looting's lost drop, Unbreaking's doubled drain — are not here. Each of those is carried
     * by the thing that cancelled the action or by the arithmetic in the roll, and doing them twice is the bug
     * this split is shaped to avoid. {@link #isAppliedElsewhere} names them so a caller can assert rather than
     * guess.
     *
     * @param victim the entity the player was attacking, used only to aim Knockback's self-launch. Null for
     *               every action that is not a melee attack.
     */
    public static void apply(ServerLevel level, Player player, AeBacklashRoll.Firing firing,
                             ItemStack tool, LivingEntity victim) {
        switch (firing.flavour()) {
            case STRIKE_SELF -> strikeSelf(level, player, firing);
            case IGNITE_SELF -> player.igniteForTicks(IGNITE_TICKS);
            case LAUNCH_SELF -> launchSelf(player, victim);
            case MINING_FATIGUE -> player.addEffect(
                new MobEffectInstance(MobEffects.MINING_FATIGUE, FATIGUE_TICKS, FATIGUE_AMPLIFIER), player);
            // Section 9's three weapon powers, each the power turned around. One method, because the
            // difference between them is the sentence a player is told and not the arithmetic -- see
            // NativePowers.INVERTED_DAMAGE_PER_LEVEL for why that is a decision rather than laziness.
            case SIPHON_REVERSED, ECHO_INWARD, ARC_EARTHED -> invert(level, player, firing);
            // Soulbound. The item is kept either way; what a firing changes is the state it is kept in.
            case RETURNED_SPENT -> returnSpent(tool);
            case MISFIRE, CONSUME_DROP, UNREDUCED_HIT, DOUBLE_DRAIN, THORNS_INWARD, STASIS_FAILED -> {
                // Deliberately nothing. See isAppliedElsewhere -- each of these is the cancellation itself, the
                // arithmetic in the roll, or a suppression the handler performs on the event.
            }
        }
    }

    /**
     * Whether this consequence is carried by something other than {@link #apply}.
     *
     * <p>Written out rather than left implicit because "the switch has no case for it" and "the consequence was
     * forgotten" look identical at a glance, and a forgotten consequence is invisible in play — the action
     * still fizzles, so the backlash reads as working.
     */
    public static boolean isAppliedElsewhere(BacklashFlavour flavour) {
        return switch (flavour) {
            // The cancelled swing is the lost drop: a mob that was never hit drops nothing, and a block that
            // never broke yields nothing. Section 7's row describes the outcome of the fizzle rather than an
            // extra punishment on top of it.
            case CONSUME_DROP -> true;
            // The cancelled shot, plus the arrow the handler consumes.
            case MISFIRE -> true;
            // A reduction modifier on the damage event, which is the only place it can be done.
            case UNREDUCED_HIT -> true;
            // Arithmetic, resolved inside the roll so the reported cost and the actual cost agree.
            case DOUBLE_DRAIN -> true;
            // Both halves live outside this class: the handler adds the damage to the incoming hit, and a
            // mixin cancels the retaliation vanilla would otherwise fire off the same piece.
            case THORNS_INWARD -> true;
            // Multiplies the incoming hit, and denies the save that was coming -- both on the damage event,
            // which is the only place either can happen. AeStasisFailure carries the denial across.
            case STASIS_FAILED -> true;
            case STRIKE_SELF, IGNITE_SELF, LAUNCH_SELF, MINING_FATIGUE,
                 SIPHON_REVERSED, ECHO_INWARD, ARC_EARTHED, RETURNED_SPENT -> false;
        };
    }

    /**
     * Soulbound's backlash: the item survives the death and arrives <b>spent</b>.
     *
     * <p>The user's own rule, and the better of the two obvious answers. Losing the item would have made a
     * backlashing Soulbound strictly worse than no Soulbound at all — the only row in section 7's table that
     * would punish a player for owning an enchantment rather than for leaning on it. This keeps the promise
     * and charges for it.
     *
     * <p><b>The integrity half is the one that matters.</b> Zero integrity is not a number in this mod, it is
     * a state: {@link BacklashChance} treats it as backlash turned permanent, so the item comes back working
     * and unreliable — which is precisely what it had been warning its owner about.
     *
     * <p>An item with no durability bar takes no damage and keeps only that half, and an item with no pool is
     * given none. Handing one out here would be inventing a resource for it, and the pool's size is
     * still-open 22 — there is no honest number to invent.
     */
    private static void returnSpent(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }

        int max = stack.getMaxDamage();
        if (max > 0) {
            stack.setDamageValue(UtilityPowers.soulboundDamage(max));
        }
        if (AeIntegrity.hasPool(stack)) {
            AeIntegrity.spend(stack, Integer.MAX_VALUE);
        }
    }

    /**
     * The blow lands on the wielder instead of the target.
     *
     * <p>Uses {@code magic()} rather than the player as their own attacker. A self-inflicted
     * {@code playerAttack} would credit the player with hitting themselves, which shows up in the death message
     * as something that reads like a bug, and would run the attacker-side enchantment effects of the very sword
     * that just backlashed.
     */
    private static void strikeSelf(ServerLevel level, Player player, AeBacklashRoll.Firing firing) {
        // Scaled by how far past the cap the enchantment sits rather than by the blow that was about to land.
        // The swing was cancelled, so there is no blow to measure -- and taking the damage the player would
        // have dealt would make a stronger weapon hurt more to hold, which is the rule the mod already carries
        // through depth. One heart at the first borrowed level, and up from there.
        float damage = 2.0F + firing.depthPastCap();
        player.hurtServer(level, level.damageSources().magic(), damage);
    }

    /**
     * The wielder is launched, not the target.
     *
     * <p>Aimed away from the victim, so the player is thrown back from the thing they swung at rather than in a
     * direction with no story. With no victim to aim from — which should not happen, since Knockback's row is
     * melee-only — it falls back to the way the player is facing.
     */
    private static void launchSelf(Player player, LivingEntity victim) {
        double dx = victim == null ? -player.getLookAngle().x : player.getX() - victim.getX();
        double dz = victim == null ? -player.getLookAngle().z : player.getZ() - victim.getZ();

        // knockback() pushes *away* from the vector it is given, so the vector points from the victim to the
        // player and is negated here to send the player backwards off the victim.
        player.knockback(LAUNCH_POWER, -dx, -dz, player.damageSources().magic(), 0.0F);
    }

    /**
     * A weapon power turns on its wielder.
     *
     * <p>Scaled by the enchantment's <b>level</b>, not by its depth past the cap, which is the one place these
     * rows differ arithmetically from section 7's. All four of section 9's powers are
     * {@link BacklashTiming#BASE} — dangerous at levels the game itself would grant — and at those levels
     * depth is zero, so a depth-scaled consequence would be no consequence at all.
     *
     * <p>Magic rather than the player attacking themselves, for the same reason {@link #strikeSelf} gives:
     * a self-inflicted {@code playerAttack} reads as a bug in the death message and would run the weapon's own
     * attacker-side effects — including, for a weapon carrying two of these, the other one.
     */
    private static void invert(ServerLevel level, Player player, AeBacklashRoll.Firing firing) {
        player.hurtServer(level, level.damageSources().magic(), NativePowers.invertedDamage(firing.level()));
    }

    /**
     * The tool slips: mining progress is lost and the tool is briefly unusable.
     *
     * <p>This is the mining fizzle for <em>every</em> enchantment whose backlash lands on a block break, not
     * just Efficiency's. It replaces the earlier reading of section 7's Fortune row, which had the block break
     * and destroy its own drop — a punishment that deletes the thing a player was mining for and that section 8
     * flatly contradicts by saying the block does not break. A slip costs time instead, which is the currency
     * section 8 already chose.
     *
     * <p>The lost progress needs no code: the break is cancelled, the block is still there, and vanilla makes
     * the player mine it again from nothing. The cooldown is what stops that being free.
     */
    public static void slip(Player player, ItemStack tool) {
        if (!tool.isEmpty()) {
            player.getCooldowns().addCooldown(tool, SLIP_COOLDOWN_TICKS);
        }
    }

}
