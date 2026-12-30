package io.github.asdru22.fridium.content.progression;

import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.server.route.FoundCoins;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class RaisePriceTest {
    private static final int DEPTHS = 20;
    /**
     * What a hero wears: a weapon, three pieces of armor and two artefacts.
     */
    private static final int WORN = EquipSlot.values().length;

    @Test
    void eachLevelCostsAsMuchAsItsDepthAsksUntilAreasStopGrowing() {
        assertEquals(List.of(42, 49, 49, 56, 56, 63, 63, 70, 70, 70, 70),
            IntStream.rangeClosed(2, 12).mapToObj(depth -> RaisePrice.of(depth - 1, depth)).toList());
        assertEquals(70, RaisePrice.of(99, 100));
    }

    @Test
    void severalLevelsAtOnceCostWhatTheyCostOneByOne() {
        assertEquals(42 + 49 + 49 + 56, RaisePrice.of(1, 5));
        for (int from = 1; from < DEPTHS; from++)
            for (int to = from + 1; to <= DEPTHS; to++) {
                int steps = 0;
                for (int level = from; level < to; level++) steps += RaisePrice.of(level, level + 1);
                assertEquals(steps, RaisePrice.of(from, to), from + " to " + to);
            }
    }

    @Test
    void anItemNeverGoesDownNorStaysForAPrice() {
        assertThrows(IllegalArgumentException.class, () -> RaisePrice.of(3, 3));
        assertThrows(IllegalArgumentException.class, () -> RaisePrice.of(3, 2));
        assertThrows(IllegalArgumentException.class, () -> RaisePrice.of(0, 2));
    }

    /**
     * The average of a depth swings with how many games end a zone there, whose two rooms give a third of the coins of a
     * big area: so over the whole run it must be 4.2 times, and at any one depth near it. Fails when mobs, their coins, or the
     * rooms change enough: then tune {@link RaisePrice}.
     */
    @Test
    void raisingAllAHeroWearsByADepthTakesAboutFourTimesTheCoinsFoundThere() {
        assertEquals(6, WORN);
        double found = 0, paid = 0;
        var table = new ArrayList<String>();
        var shares = new ArrayList<Double>();
        for (int depth = 2; depth <= DEPTHS; depth++) {
            double coins = FoundCoins.average(depth);
            int price = WORN * RaisePrice.of(depth - 1, depth);
            table.add(String.format("depth %d: found %.1f, all raised %d, %.0f%%", depth, coins, price, 100 * price / coins));
            shares.add(price / coins);
            found += coins;
            paid += price;
        }
        var all = String.join("\n", table);
        System.out.println(all + String.format("%nrun: found %.0f, all raised %.0f, %.1f%%", found, paid, 100 * paid / found));
        assertEquals(4.2, paid / found, 0.2, all);
        for (double share : shares) assertTrue(share > 3.5 && share < 5.6, all);
    }
}
