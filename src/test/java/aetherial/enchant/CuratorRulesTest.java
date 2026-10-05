package aetherial.enchant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class CuratorRulesTest {
    @Test
    void strokesAndRerollChancesIncreaseByLevel() {
        assertEquals(10, CuratorRules.strokeInterval(0));
        assertEquals(8, CuratorRules.strokeInterval(1));
        assertEquals(6, CuratorRules.strokeInterval(2));
        assertEquals(5, CuratorRules.strokeInterval(3));
        assertEquals(0.25, CuratorRules.rareRerollChance(1));
        assertEquals(0.50, CuratorRules.rareRerollChance(2));
        assertEquals(0.75, CuratorRules.rareRerollChance(3));
    }

    @Test
    void rerollOnlyUpgradesToRareAndNeverAddsAnotherItem() {
        List<String> common = List.of("brick");
        List<String> rare = List.of("template");
        AtomicInteger draws = new AtomicInteger();
        assertSame(common, CuratorRules.preferRare(common, () -> {
            draws.incrementAndGet();
            return rare;
        }, "template"::equals, 1, 0.25));
        assertEquals(0, draws.get());
        assertSame(rare, CuratorRules.preferRare(common, () -> {
            draws.incrementAndGet();
            return rare;
        }, "template"::equals, 1, 0.24));
        assertEquals(1, draws.get());
        assertSame(common, CuratorRules.preferRare(common, () -> List.of("pottery sherd"),
            "template"::equals, 3, 0.0));
        assertSame(rare, CuratorRules.preferRare(rare, () -> {
            draws.incrementAndGet();
            return common;
        }, "template"::equals, 3, 0.0));
        assertEquals(1, draws.get());
    }
}
