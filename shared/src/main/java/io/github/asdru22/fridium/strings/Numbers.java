package io.github.asdru22.fridium.strings;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * How a player-facing count is printed, so big ones stay short enough to read and to fit.
 */
public final class Numbers {
    /**
     * One per power of 1000, from 1000 up. Past the last, the number before it keeps growing.
     */
    private static final String[] SUFFIXES = {"k", "m", "b", "t"};
    private static final BigDecimal THOUSAND = BigDecimal.valueOf(1000);

    private Numbers() {
    }

    /**
     * Below 1000, at most two decimals; from there on, at most one and a suffix: {@code 999}, {@code 1k},
     * {@code 1.2k}, {@code 12.4m}. Trailing zeros are dropped. Rounds toward zero, so {@code 999_999} never reads
     * {@code 1000k}.
     */
    public static String compact(double v) {
        if (!Double.isFinite(v)) return String.valueOf(v);
        // Rounding far down the decimals first keeps a sum such as 0.29 * 100 from being cut to 28.99.
        var n = BigDecimal.valueOf(v).setScale(6, RoundingMode.HALF_UP);
        if (n.abs().compareTo(THOUSAND) < 0) return plain(n.setScale(2, RoundingMode.DOWN));
        int suffix = -1;
        do {
            n = n.movePointLeft(3);
            suffix++;
        } while (n.abs().compareTo(THOUSAND) >= 0 && suffix < SUFFIXES.length - 1);
        return plain(n.setScale(1, RoundingMode.DOWN)) + SUFFIXES[suffix];
    }

    private static String plain(BigDecimal n) {
        return n.stripTrailingZeros().toPlainString();
    }
}
