package io.github.asdru22.fridium.random;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WeightedTest {
    record Option(String name, int weight) {
    }

    @Test
    void picksInProportionToWeight() {
        var heavy = new Option("heavy", 3);
        var light = new Option("light", 1);
        var weighted = new Weighted<>(List.of(heavy, light), Option::weight);
        var rng = new SplittableRandom(7);
        int heavyPicks = 0, picks = 40_000;
        for (int i = 0; i < picks; i++) if (weighted.pick(rng) == heavy) heavyPicks++;
        assertEquals(0.75, heavyPicks / (double) picks, 0.02);
    }

    @Test
    void refusesNoEntriesAndWeightsBelowOne() {
        assertThrows(IllegalArgumentException.class, () -> new Weighted<>(List.<Option>of(), Option::weight));
        assertThrows(IllegalArgumentException.class,
            () -> new Weighted<>(List.of(new Option("zero", 0)), Option::weight));
    }
}
