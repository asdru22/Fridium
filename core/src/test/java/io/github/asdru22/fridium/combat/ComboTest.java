package io.github.asdru22.fridium.combat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class ComboTest {
    @Test
    void repeatedIsAllItsStrikesAgainAtTheSamePace() {
        var combo = Combo.of(0.1f, 100, 50);
        assertSame(combo, combo.repeated(0));
        var twice = combo.repeated(1);
        assertEquals(0.1f, twice.interval());
        assertEquals(List.of(1.0, 0.5, 1.0, 0.5), IntStream.range(0, twice.strikes()).mapToObj(twice::share).toList());
    }

    @Test
    void aSingleStrikeRepeatedGetsAPause() {
        assertSame(Combo.SINGLE, Combo.SINGLE.repeated(0));
        assertEquals(new Combo(0.12f, List.of(100.0), 3, false), Combo.SINGLE.repeated(2));
    }

    @Test
    void theLastStrikeOfEachRoundIsKnown() {
        var fangs = Combo.of(0.1f, 100, 100, 100).lastCritting().repeated(1);
        assertEquals(List.of(2, 5), IntStream.range(0, fangs.strikes()).filter(fangs::endsRound).boxed().toList());
        assertEquals(List.of(2, 5), IntStream.range(0, fangs.strikes()).filter(fangs::crits).boxed().toList());
        assertTrue(Combo.SINGLE.endsRound(0));
        assertFalse(Combo.SINGLE.crits(0));
    }

    @Test
    void severalRoundsNeedTimeBetweenThem() {
        assertThrows(IllegalArgumentException.class, () -> new Combo(0, List.of(100.0), 2, false));
        assertThrows(IllegalArgumentException.class, () -> new Combo(0.1f, List.of(100.0), 0, false));
    }
}
