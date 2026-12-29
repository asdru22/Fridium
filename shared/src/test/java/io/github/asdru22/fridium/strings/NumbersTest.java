package io.github.asdru22.fridium.strings;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NumbersTest {
    @Test
    void belowAThousandStaysAsIs() {
        assertEquals("0", Numbers.compact(0));
        assertEquals("999", Numbers.compact(999));
        assertEquals("0.25", Numbers.compact(0.25));
        assertEquals("29", Numbers.compact(0.29 * 100));
        assertEquals("999.99", Numbers.compact(999.999));
    }

    @Test
    void contractsWithASuffix() {
        assertEquals("1k", Numbers.compact(1000));
        assertEquals("1.2k", Numbers.compact(1200));
        assertEquals("12.4m", Numbers.compact(12_400_000));
        assertEquals("3b", Numbers.compact(3e9));
        assertEquals("2.5t", Numbers.compact(2.5e12));
    }

    @Test
    void roundsDown() {
        assertEquals("999.9k", Numbers.compact(999_999));
        assertEquals("1.9k", Numbers.compact(1999));
    }

    @Test
    void negativesRoundTowardZero() {
        assertEquals("-5", Numbers.compact(-5));
        assertEquals("-1.2k", Numbers.compact(-1299));
    }

    @Test
    void pastTheLastSuffixKeepsCounting() {
        assertEquals("1500t", Numbers.compact(1.5e15));
    }
}
