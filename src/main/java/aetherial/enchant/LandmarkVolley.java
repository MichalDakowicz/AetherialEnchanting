package aetherial.enchant;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.effects.EnchantmentValueEffect;

import aetherial.enchant.LandmarkBallistics.Kind;
import aetherial.enchant.LandmarkPrediction.Launch;
import aetherial.enchant.LandmarkPrediction.Shot;

/**
 * Every projectile a bow or crossbow would launch if fired this instant, in the order the game spawns them, each as
 * a {@link Shot} for {@link LandmarkPrediction} to fly: Landmark draws one line and one marker per projectile, so a
 * Multishot volley shows all its arrows and a Pearlshot crossbow its arrows and its pearl.
 *
 * <p><b>Here rather than in the client's preview</b> because the gametests must build the very same volley the
 * preview draws and hold each shot against a real projectile, and the client's classes do not load on the gametest
 * server. Nothing in it is client-only: it reads the weapon and the shooter, as the game's own shot does.
 *
 * <p><b>The count and the spread come from the enchantments' own effect data</b>, read as
 * {@code EnchantmentHelper.processProjectileCount} and {@code processProjectileSpread} read it, so a data pack that
 * changes Multishot, or another mod's enchantment with the same effects, is drawn as it will fire. Those two helpers
 * need a {@code ServerLevel}, which the client has not got, but only to build the loot context for each effect's
 * {@code requirements}: the enchantment registry is synchronised to the client with its full codec, effects
 * included, and an effect's value — for vanilla Multishot a {@code LevelBasedValue} added per level — is worked out
 * from the level alone. So the effects are applied here exactly as the helpers apply them, and only an effect that
 * carries requirements is left out, because nothing on the client can test them. Vanilla's Multishot has none; a
 * data pack that gives one conditions will show the volley without it. Taking the conditions as met instead would
 * draw arrows the shot may not fire, where leaving them out draws only arrows it will, and the preview's rule is to
 * show nothing it cannot vouch for. Vanilla does the same on the client for Quick Charge: {@code getChargeDuration}
 * runs its unconditioned effect there, with the holder's random.
 *
 * <p>No fallback to vanilla's numbers (two more arrows and ten degrees a level) was needed, and none is kept: the data
 * is always on the client, and a hard-coded Multishot would be wrong for exactly the packs that change it.
 */
public final class LandmarkVolley {
    /** {@code CrossbowItem}'s private shot speeds; a firework anywhere in the load slows the whole volley. */
    private static final float CROSSBOW_ARROW_POWER = 3.15F;
    private static final float CROSSBOW_FIREWORK_POWER = 1.6F;

    private LandmarkVolley() {}

    /**
     * What a bow released now at {@code speed} would loose: one pearl with Pearlshot active, else as many arrows as
     * the bow's projectile-count effects make, fanned out by its spread.
     *
     * <p>A Pearlshot bow looses its one pearl whatever Multishot says, because {@code BowPearlshotMixin} hands the
     * release a single projectile in place of vanilla's drawn ones. Multishot is a crossbow enchantment, but nothing
     * stops a bow from carrying it, and vanilla's bow draws and fans a volley for one exactly as a crossbow does, only
     * turning the yaw rather than the view.
     *
     * @param speed the launch speed the release would pass, draw and Pullback included; the caller knows the draw
     */
    public static List<Shot> bow(Player shooter, ItemStack bow, float speed) {
        if (AePearlshot.active(shooter, bow)) {
            return List.of(new Shot(Launch.BOW, Kind.PEARL, speed, 0.0F));
        }
        Kind kind = arrowKind(shooter, bow);
        int count = projectileCount(shooter, bow);
        float spread = projectileSpread(shooter, bow);
        List<Shot> shots = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            shots.add(new Shot(Launch.BOW, kind, speed, LandmarkSpread.angle(i, count, spread)));
        }
        return shots;
    }

    /**
     * What a crossbow would fire now: its load if it is charged, else what it is charging would load — as many of the
     * ammunition {@code getProjectile} hands the charge as the count effects make, which is {@code draw}'s rule.
     *
     * <p>Every entry takes its own angle slot, fireworks included, since {@code ProjectileWeaponItem.shoot} fans the
     * whole list; only the arrows get a shot, because fireworks fly their own way and are not previewed. A firework
     * anywhere in the load slows every arrow in it to the firework speed. With Pearlshot active and an arrow in the
     * load, the pearl {@code CrossbowPearlshotMixin} adds after the volley comes last, at the volley's speed, along the
     * crosshair. A load without an arrow in it gives nothing, the pearl included, because the mixin only adds it to a
     * volley carrying one.
     */
    public static List<Shot> crossbow(Player shooter, ItemStack crossbow) {
        ChargedProjectiles charged = crossbow.getOrDefault(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.EMPTY);
        Kind kind = arrowKind(shooter, crossbow);
        List<Shot> shots = new ArrayList<>();
        float speed;
        if (charged.isEmpty()) {
            if (!shooter.getProjectile(crossbow).is(ItemTags.ARROWS)) {
                return List.of();
            }
            speed = CROSSBOW_ARROW_POWER;
            int count = projectileCount(shooter, crossbow);
            float spread = projectileSpread(shooter, crossbow);
            for (int i = 0; i < count; i++) {
                shots.add(new Shot(Launch.CROSSBOW, kind, speed, LandmarkSpread.angle(i, count, spread)));
            }
        } else {
            List<ItemStackTemplate> load = charged.items();
            speed = charged.contains(Items.FIREWORK_ROCKET) ? CROSSBOW_FIREWORK_POWER : CROSSBOW_ARROW_POWER;
            float spread = projectileSpread(shooter, crossbow);
            for (int i = 0; i < load.size(); i++) {
                if (load.get(i).is(ItemTags.ARROWS)) {
                    shots.add(new Shot(Launch.CROSSBOW, kind, speed, LandmarkSpread.angle(i, load.size(), spread)));
                }
            }
        }
        if (!shots.isEmpty() && AePearlshot.active(shooter, crossbow)) {
            shots.add(new Shot(Launch.CROSSBOW_PEARL, Kind.PEARL, speed, 0.0F));
        }
        return shots;
    }

    /**
     * The tag as well as the level, because that is {@code ProjectileBubblestreamMixin}'s own test: a weapon outside
     * the tag that carries the enchantment anyway fires ordinary arrows, and the preview must say so.
     */
    private static Kind arrowKind(Player shooter, ItemStack weapon) {
        boolean bubblestream = weapon.is(AeEnchantments.BUBBLESTREAM_ENCHANTABLE)
            && level(shooter, weapon, AeEnchantments.BUBBLESTREAM) > 0;
        return bubblestream ? Kind.BUBBLESTREAM_ARROW : Kind.ARROW;
    }

    /** {@code EnchantmentHelper.processProjectileCount} from one, without the requirements it cannot test here. */
    private static int projectileCount(Player shooter, ItemStack weapon) {
        return Math.max(0, (int)unconditioned(shooter, weapon, EnchantmentEffectComponents.PROJECTILE_COUNT, 1.0F));
    }

    /** {@code EnchantmentHelper.processProjectileSpread} from zero, likewise. */
    private static float projectileSpread(Player shooter, ItemStack weapon) {
        return Math.max(0.0F, unconditioned(shooter, weapon, EnchantmentEffectComponents.PROJECTILE_SPREAD, 0.0F));
    }

    /**
     * Runs every enchantment's effects of one value type over {@code start}, as {@code modifyEntityFilteredValue}
     * does — in the item's enchantment order, each effect on the running value, with the shooter's random — skipping
     * any effect with requirements (see the class comment for why skipped rather than applied).
     *
     * <p>Through {@code EnchantmentHelper.runIterationOnItem}, the same walk the game's helpers take, so NeoForge's
     * gameplay-only enchantments are counted as the shot counts them. The value is kept as a float and truncated by
     * the caller, as {@code MutableFloat.intValue} truncates it.
     */
    private static float unconditioned(Player shooter, ItemStack weapon,
                                       DataComponentType<List<ConditionalEffect<EnchantmentValueEffect>>> component,
                                       float start) {
        float[] value = {start};
        EnchantmentHelper.runIterationOnItem(weapon, (enchantment, level) -> {
            for (ConditionalEffect<EnchantmentValueEffect> effect : enchantment.value().getEffects(component)) {
                if (effect.requirements().isEmpty()) {
                    value[0] = effect.effect().process(level, shooter.getRandom(), value[0]);
                }
            }
        });
        return value[0];
    }

    private static int level(Player shooter, ItemStack weapon, ResourceKey<Enchantment> key) {
        return shooter.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(key).map(weapon.getEnchantments()::getLevel).orElse(0);
    }
}
