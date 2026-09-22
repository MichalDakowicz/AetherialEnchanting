package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InscriptionCostTest {
    @Test
    void jumpingToFiveCostsTheSameAsBuyingEveryStep() {
        InscriptionCost.Price direct = InscriptionCost.craft(0, 5, 5, 1);
        int steps = 0;
        int lapis = 0;
        int amethyst = 0;
        int diamonds = 0;
        for (int level = 1; level <= 5; level++) {
            InscriptionCost.Price step = InscriptionCost.craft(level - 1, level, 5, 1);
            steps += step.experience();
            lapis += step.ingredients().lapis();
            amethyst += step.ingredients().amethyst();
            diamonds += step.ingredients().diamonds();
        }
        assertEquals(steps, direct.experience());
        assertEquals(lapis, direct.ingredients().lapis());
        assertEquals(amethyst, direct.ingredients().amethyst());
        assertEquals(diamonds, direct.ingredients().diamonds());
        assertTrue(InscriptionCost.craft(1, 5, 5, 1).ingredients().lapis()
            < direct.ingredients().lapis());
    }

    @Test
    void rareSingleLevelEnchantmentsNeedMoreThanCommonOnes() {
        InscriptionCost.Price common = InscriptionCost.craft(0, 1, 1, 1);
        InscriptionCost.Price rare = InscriptionCost.craft(0, 1, 1, 4);
        assertTrue(rare.experience() > common.experience());
        assertTrue(rare.ingredients().types() > common.ingredients().types());
    }

    @Test
    void overCapOnlyAdvancesOneLevelAndHasAReachableRecipe() {
        assertThrows(IllegalArgumentException.class, () -> InscriptionCost.craft(0, 6, 5, 1));
        InscriptionCost.Price next = InscriptionCost.craft(5, 6, 5, 1);
        assertEquals(1, next.ingredients().tomes());
        assertTrue(next.ingredients().types() <= 4);
        assertTrue(next.experience() < 1_000_000);
    }

    @Test
    void datapackMaximumCannotOverflowTheCurrencyOrOfferingStack() {
        InscriptionCost.Price max = InscriptionCost.craft(0, 255, 255, 4);
        assertTrue(max.experience() > 0);
        assertTrue(max.essence() > 0);
        assertTrue(max.ingredients().lapis() <= 64);
        assertTrue(max.ingredients().amethyst() <= 64);
        assertTrue(max.ingredients().diamonds() <= 64);
    }
}
