package aetherial.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

/**
 * When a cached survey has gone off — tested without a game, because every way it can be wrong is quiet.
 *
 * <p>A cache that recomputes too often is a performance bug nobody reports and a profiler finds; one that
 * recomputes too rarely shows a player a room they no longer have. Neither throws. So the rule gets a test
 * rather than a comment, and the counting supplier below is the whole point — the assertions are mostly about
 * <i>how many times the expensive thing ran</i>, which is the thing the class exists to control.
 */
class SurveyCacheTest {
    private static final long MAX_AGE = 40L;

    /** A supplier that says how often it was asked, and hands back a different value each time. */
    private static final class Counting implements Supplier<String> {
        private final AtomicInteger calls = new AtomicInteger();

        @Override
        public String get() {
            return "survey-" + this.calls.incrementAndGet();
        }

        int calls() {
            return this.calls.get();
        }
    }

    @Nested
    @DisplayName("an empty cache")
    class Empty {
        @Test
        @DisplayName("computes on the first ask")
        void computesOnce() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            assertEquals("survey-1", cache.get(100L, compute));
            assertEquals(1, compute.calls());
        }

        @Test
        @DisplayName("is not fresh, and says so without computing")
        void isNotFresh() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);

            assertFalse(cache.isFresh(100L));
        }
    }

    @Nested
    @DisplayName("a held value")
    class Held {
        @Test
        @DisplayName("is reused for every ask in the same tick")
        void reusedInSameTick() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(100L, compute);
            cache.get(100L, compute);
            cache.get(100L, compute);

            // The case that matters most in play: a GUI panel and an in-world renderer asking on the same tick
            // must cost one scan between them, not three.
            assertEquals(1, compute.calls());
        }

        @Test
        @DisplayName("is reused right up to the last tick of its age")
        void reusedUntilTheEdge() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(100L, compute);
            cache.get(100L + MAX_AGE - 1L, compute);

            assertEquals(1, compute.calls());
        }

        @Test
        @DisplayName("is recomputed on the tick its age runs out")
        void recomputedAtTheEdge() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(100L, compute);

            // Exactly at the age, not one past it. Stated as a test because "<" and "<=" are indistinguishable
            // in play and the boundary is the only place the two differ.
            assertEquals("survey-2", cache.get(100L + MAX_AGE, compute));
            assertEquals(2, compute.calls());
        }
    }

    @Nested
    @DisplayName("invalidate")
    class Invalidate {
        @Test
        @DisplayName("forces a recompute even in the same tick")
        void forcesRecomputeSameTick() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(100L, compute);
            cache.invalidate();

            // The whole reason the signal exists alongside the age: a player who just placed a brazier should
            // not wait two seconds to see it counted.
            assertEquals("survey-2", cache.get(100L, compute));
            assertEquals(2, compute.calls());
        }

        @Test
        @DisplayName("leaves the cache reporting itself not fresh")
        void reportsNotFresh() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);

            cache.get(100L, new Counting());
            cache.invalidate();

            assertFalse(cache.isFresh(100L));
        }
    }

    @Nested
    @DisplayName("the clock")
    class Clock {
        @Test
        @DisplayName("moving backwards forces a recompute rather than freezing the value")
        void backwardsTimeRecomputes() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(10_000L, compute);

            // /time set moves game time backwards. Without the negative-age branch the stamp sits in the
            // future, every age is negative, and this cache would be "fresh" until the clock caught up --
            // which for a large jump is hours of a survey that can never be recomputed.
            assertFalse(cache.isFresh(50L));
            assertEquals("survey-2", cache.get(50L, compute));
            assertEquals(2, compute.calls());
        }

        @Test
        @DisplayName("standing still does not make a value immortal")
        void sameTickForeverStillExpires() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            Counting compute = new Counting();

            cache.get(0L, compute);
            cache.get(MAX_AGE, compute);
            cache.get(2L * MAX_AGE, compute);

            assertEquals(3, compute.calls());
        }
    }

    @Nested
    @DisplayName("a null computed value")
    class NullValue {
        @Test
        @DisplayName("is cached rather than recomputed forever")
        void nullIsHeld() {
            SurveyCache<String> cache = new SurveyCache<>(MAX_AGE);
            AtomicInteger calls = new AtomicInteger();
            Supplier<String> computesNull = () -> {
                calls.incrementAndGet();
                return null;
            };

            cache.get(100L, computesNull);
            cache.get(100L, computesNull);

            // Why `held` is a field of its own rather than a null check on the value: a cache that treated a
            // null result as "nothing cached" would recompute the expensive thing on every single ask, which
            // is the exact failure this class exists to prevent, arriving by the back door.
            assertEquals(1, calls.get());
            assertTrue(cache.isFresh(100L));
        }
    }
}
