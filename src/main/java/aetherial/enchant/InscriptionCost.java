package aetherial.enchant;

/**
 * The common recipe for every registered enchantment. Rarity changes the price, never availability.
 *
 * <p>The requested level is the result. There is no roll that can silently turn a chosen V into a III. Charging
 * the sum of each level added means a direct I-to-V inscription and four separate upgrades have the same base
 * cost; neither route can evade the expensive last steps. The numbers are provisional balance values.
 */
public final class InscriptionCost {
    public record Ingredients(int lapis, int amethyst, int diamonds, int tomes) {
        public int types() {
            return (this.lapis > 0 ? 1 : 0) + (this.amethyst > 0 ? 1 : 0)
                + (this.diamonds > 0 ? 1 : 0) + (this.tomes > 0 ? 1 : 0);
        }
    }

    public record Price(int essence, int experience, Ingredients ingredients) {}

    private InscriptionCost() {}

    /** Vanilla's published weight and anvil cost decide how much focus a choice needs. */
    public static int rarity(int weight, int anvilCost) {
        int band = weight >= 10 ? 1 : weight >= 5 ? 2 : weight >= 2 ? 3 : 4;
        return Math.min(4, band + (anvilCost >= 8 ? 1 : 0));
    }

    public static Price craft(int current, int target, int vanillaMax, int rarity) {
        if (current < 0 || target <= current || target < 1 || target > 255 || vanillaMax < 1
                || rarity < 1 || rarity > 4) {
            throw new IllegalArgumentException("invalid inscription level or rarity");
        }
        boolean overCap = target > vanillaMax;
        if (overCap && (current != target - 1 || current < vanillaMax)) {
            throw new IllegalArgumentException("an over-cap inscription raises an existing enchantment once");
        }

        long work = 0;
        for (int level = current + 1; level <= target; level++) {
            work += (long) level * level;
        }
        long multiplier = overCap ? 4L : 1L;
        // A chosen glyph is dearer than moving a found copy, but a vanilla-cap enchantment should remain
        // attainable through ordinary play. The reagents and over-cap tome carry the harder ritual gate.
        int essence = capped(3L * rarity * work * multiplier);
        int experience = capped(4L * rarity * work * multiplier);

        // Reagents describe the added tier, not the finished item's entire history. A player who paid
        // for tier III already has its lapis, amethyst and diamond investment in the item; IV charges the
        // difference to IV. This also makes a direct I-to-V upgrade use the same reagents as four steps.
        Ingredients ingredients = new Ingredients(
            Math.min(64, 2 * (target - current) * rarity),
            Math.min(64, Math.max(0, amethystAt(target, rarity) - amethystAt(current, rarity))),
            Math.min(64, Math.max(0, diamondsAt(target, rarity) - diamondsAt(current, rarity))),
            overCap ? 1 : 0);
        return new Price(essence, experience, ingredients);
    }

    /** Moving an existing library copy is cheaper because the enchantment has already been made. */
    public static Price transfer(int level, int rarity) {
        if (level < 1 || level > 255 || rarity < 1 || rarity > 4) {
            throw new IllegalArgumentException("invalid library entry");
        }
        long work = (long) level * level * rarity;
        return new Price(capped(4 * work), capped(3 * work), new Ingredients(0, 0, 0, 0));
    }

    private static int amethystAt(int level, int rarity) {
        return level > 0 && level + rarity - 1 >= 3 ? level * rarity : 0;
    }

    private static int diamondsAt(int level, int rarity) {
        return Math.max(0, level + rarity - 4);
    }

    private static int capped(long amount) {
        // An enchantment from another datapack may declare max_level=255. A capped price remains attainable
        // with Minecraft's int-sized experience bank rather than wrapping negative or becoming impossible.
        return (int) Math.min(1_000_000L, amount);
    }
}
