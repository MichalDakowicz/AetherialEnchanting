package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import aetherial.integrity.AeIntegrity;
import aetherial.integrity.Integrity;
import aetherial.registry.AeDataComponents;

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
     * How long the slipped tool shows a cooldown sweep, in ticks.
     *
     * <p><b>This blocks nothing, and an earlier version of this comment claimed it did.</b> An item cooldown is
     * consulted only on the <i>use</i> path — {@code ServerPlayerGameMode.useItem} and {@code useItemOn}, and
     * their client twins. Nothing in {@code destroyBlock} or the block-break packet handler looks at it, so on
     * a pickaxe {@code addCooldown} is a sweep across the hotbar icon and nothing more. The user found this in
     * play; it was verified against the sources afterwards.
     *
     * <p>It is kept anyway, as exactly what it turned out to be: <b>the tell</b>. A backlash the player cannot
     * see is a backlash they will call a dropped input, and the sweep is the one part of a slip that is
     * unmistakable at the moment it happens. The cost lives in the two constants below.
     */
    public static final int SLIP_COOLDOWN_TICKS = 15;

    /**
     * How long a slipped tool digs badly for, in ticks. One second.
     *
     * <p>The <b>tempo</b> half of section 8's fizzle, and the part the cooldown was wrongly credited with. A
     * cancelled break on its own costs whatever the block was worth — real on obsidian, nothing on dirt — so
     * without this the mining backlash would be ignorable in exactly the places mining is already cheap.
     *
     * <p><b>Hidden, which is the user's own condition and not a detail.</b> Mining fatigue is a status effect
     * a player recognises and reads as "something cursed me for a while"; this is a stumble, and a second of it
     * with an icon would be louder than the thing it is describing. See {@link #slip} for what "hidden" can and
     * cannot mean at 26.2.
     */
    public static final int SLIP_FATIGUE_TICKS = 20;

    /**
     * How badly a slipped tool digs for that second.
     *
     * <p>Vanilla's own scale, read out of {@code Player.getDestroySpeed}, is not linear and is worth having
     * here because the numbers are nothing like their roman numerals suggest:
     *
     * <pre>
     *   amplifier 0  -&gt; 30%    speed
     *   amplifier 1  -&gt;  9%
     *   amplifier 2  -&gt;  0.27%
     *   amplifier 3+ -&gt;  0.081%
     * </pre>
     *
     * <p><b>Two, so the second is actually lost.</b> At amplifier 0 a player still digs at nearly a third
     * speed, and over one second that is not a stumble — it is nothing, which is what this constant was before
     * the user asked for it to bite. At two the second is gone, which is what a slipped tool should feel like:
     * you do not dig slowly, you fumble and start again.
     *
     * <p><b>Its own constant rather than {@link #FATIGUE_AMPLIFIER}.</b> That one belongs to Efficiency's row,
     * which is five seconds and visible; five seconds at this strength would be a different and much harsher
     * punishment than section 7 describes, and sharing the number would have made this change make that one
     * silently.
     */
    public static final int SLIP_FATIGUE_AMPLIFIER = 2;

    /**
     * Durability a slip costs the tool.
     *
     * <p>The tool slipped; it took a chip. Small, and felt across a run of bad luck rather than in one event —
     * and it scales by itself, since the same chip is a larger share of a wooden pickaxe than of netherite.
     *
     * <p><b>A slip never breaks the tool</b>, which {@link #slip} enforces rather than leaves to chance. The
     * mod destroys nothing: that is the same sentence behind Soulbound's backlash and behind section 14's loot
     * teaser, and an over-capped tool lost to a coin flip would be the worst thing in the mod.
     */
    public static final int SLIP_TOOL_DAMAGE = 2;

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
            case BLEED_SELF -> AeShepherdBleeding.start(player, level);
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
            case MISFIRE, AIM_ASSIST_LOST, CONSUME_DROP, UNREDUCED_HIT, DOUBLE_DRAIN, THORNS_INWARD, STASIS_FAILED,
                 VISION_BLACKOUT, HOVER_LOST, RICOCHET_LOST, FALSE_ORE -> {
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
            case FALSE_ORE -> true;
            // The cancelled swing is the lost drop: a mob that was never hit drops nothing, and a block that
            // never broke yields nothing. Section 7's row describes the outcome of the fizzle rather than an
            // extra punishment on top of it.
            case CONSUME_DROP -> true;
            // The cancelled shot, plus the arrow the handler consumes.
            case MISFIRE -> true;
            // The shot hook offsets the arrow while leaving it in flight.
            case AIM_ASSIST_LOST -> true;
            // A reduction modifier on the damage event, which is the only place it can be done.
            case UNREDUCED_HIT -> true;
            // Arithmetic, resolved inside the roll so the reported cost and the actual cost agree.
            case DOUBLE_DRAIN -> true;
            // Both halves live outside this class: the handler adds the damage to the incoming hit, and a
            // mixin cancels the retaliation vanilla would otherwise fire off the same piece.
            case THORNS_INWARD -> true;
            // The damage-pre hook applies a single safe multiplier only while Stasis is cooling down.
            case STASIS_FAILED -> true;
            // The incoming-damage handler writes its expiry to the firing helmet; the client renderer consumes
            // that synced component.
            case VISION_BLACKOUT -> true;
            case HOVER_LOST -> true;
            case RICOCHET_LOST -> true;
            case STRIKE_SELF, IGNITE_SELF, LAUNCH_SELF, MINING_FATIGUE,
                 SIPHON_REVERSED, ECHO_INWARD, ARC_EARTHED, RETURNED_SPENT, BLEED_SELF -> false;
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
            // A worn item must not be repaired by its own backlash.
            stack.setDamageValue(Math.min(max - 1,
                Math.max(stack.getDamageValue(), UtilityPowers.soulboundDamage(max))));
        }
        AeIntegrity.on(stack).ifPresent(pool -> stack.set(AeDataComponents.INTEGRITY.get(),
            new Integrity(Math.max(1, pool.max() / 10), pool.max())));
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
     * The tool slips: the break is lost, the tool digs badly for a second, and it takes a chip.
     *
     * <p>The mining fizzle for <em>every</em> enchantment whose backlash lands on a block break, not just
     * Efficiency's. It replaces the earlier reading of section 7's Fortune row, which had the block break and
     * destroy its own drop — a punishment that deletes the thing a player was mining for and that section 8
     * flatly contradicts by saying the block does not break. A slip costs time instead, which is the currency
     * section 8 already chose.
     *
     * <p><b>Three parts, and only one of them used to be real.</b> The lost progress needs no code — the break
     * is cancelled and vanilla makes the player start the block again. The cooldown turned out to block nothing
     * on a mining tool (see {@link #SLIP_COOLDOWN_TICKS}) and is kept as the tell. The fatigue and the chip are
     * what the slip actually costs.
     *
     * <p><b>What "hidden" means here, exactly.</b> {@code visible=false} suppresses the particles,
     * {@code showIcon=false} keeps it out of the HUD — verified in {@code LivingEntity} and {@code Hud}
     * respectively. It is <i>not</i> a complete cloak: {@code EffectsInInventory} renders every active effect
     * without consulting either flag, so a player who opens their inventory inside the one second will see it.
     * That is as hidden as a mob effect gets without being something other than a mob effect.
     *
     * <p><b>Efficiency keeps its own louder version.</b> Its row in section 7 is a five-second visible fatigue,
     * which simply wins over this one while both are running — a longer, stronger instance replaces a shorter,
     * weaker one. So the enchantment whose backlash <i>is</i> fatigue still reads differently from every other
     * block-break backlash, which is what section 7 wants.
     */
    public static void slip(ServerLevel level, Player player, ItemStack tool) {
        slipCost(level, player, tool);

        // The tell, and separated from the cost above rather than inlined because the two are different kinds
        // of thing -- and because this line is the only part of a slip that cannot be exercised headlessly:
        // addCooldown sends a packet, so it needs a player with a live connection, which a gametest's mock
        // player either lacks outright or only gets by being placed in the level, where a third-party mod in
        // the shared dev mods folder rejects the payload. The cost is testable; the announcement is not.
        if (!tool.isEmpty()) {
            player.getCooldowns().addCooldown(tool, SLIP_COOLDOWN_TICKS);
        }
    }

    /**
     * What a slip actually costs: a second of bad digging, and a chip out of the tool.
     *
     * <p>Separate from {@link #slip} so it can be asserted without a client connection — see that method for
     * why the cooldown cannot be. Everything a player loses to a slip is here.
     */
    public static void slipCost(ServerLevel level, Player player, ItemStack tool) {
        // Hidden: ambient false, no particles, no HUD icon. See the javadoc for the one place it still shows.
        player.addEffect(new MobEffectInstance(
            MobEffects.MINING_FATIGUE, SLIP_FATIGUE_TICKS, SLIP_FATIGUE_AMPLIFIER, false, false, false),
            player);

        if (!tool.isEmpty()) {
            chip(tool);
        }
    }

    /**
     * Takes a chip out of the tool, and never the last of it.
     *
     * <p>{@code hurtAndBreak} would happily finish a tool off, and a slip that destroyed an over-capped pickaxe
     * on a coin flip would be the worst outcome in the mod — the one place a backlash takes something that
     * cannot be got back. So the clamp lives in {@link SlipCost}, which is game-free and swept by a test across
     * every durability, and {@code setDamageValue} is used rather than {@code hurtAndBreak} because it is the
     * only way to be sure the clamp is what decides.
     *
     * <p>An unbreakable tool — including one this mod sealed at Unbreaking X — has no damage to take and is
     * left alone. That is not a special case here: {@code isDamageableItem} already answers it.
     */
    private static void chip(ItemStack tool) {
        if (!tool.isDamageableItem()) {
            return;
        }
        tool.setDamageValue(SlipCost.chippedDamage(tool.getDamageValue(), tool.getMaxDamage(), SLIP_TOOL_DAMAGE));
    }

}
