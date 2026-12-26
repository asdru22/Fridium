package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.terrain.Terrain;
import io.github.asdru22.fridium.content.terrain.Terrains;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.OptionalInt;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ZonesTest {
    private static final int SEEDS = 100, DEPTHS = 60;

    @Test
    void theSeedAndTheDepthDecide() {
        var seen = new HashSet<ZoneDepth>();
        for (long seed = 0; seed < SEEDS; seed++) {
            assertEquals(Zones.of(seed, 7), Zones.of(seed, 7));
            seen.add(Zones.of(seed, 7));
        }
        assertTrue(seen.size() > 5, "seeds decide");
        assertThrows(IllegalArgumentException.class, () -> Zones.of(1, 0));
    }

    @Test
    void zonesOfFourToSixDepthsFollowEachOther() {
        var lengths = new HashSet<Integer>();
        for (long seed = 0; seed < SEEDS; seed++) {
            var before = Zones.of(seed, 1);
            assertEquals(1, before.zone());
            assertEquals(1, before.place());
            for (int depth = 2; depth <= DEPTHS; depth++) {
                var at = Zones.of(seed, depth);
                assertEquals(before.last() ? before.zone() + 1 : before.zone(), at.zone());
                assertEquals(before.last() ? 1 : before.place() + 1, at.place());
                if (!before.last()) assertEquals(before.length(), at.length());
                assertEquals(at.place() == at.length(), at.last());
                lengths.add(at.length());
                before = at;
            }
        }
        assertEquals(Set.of(4, 5, 6), lengths);
    }

    /**
     * So merchants and enchanters, who come every so many big areas, stay where they are once the last depth of a zone
     * is the campfire room.
     */
    @Test
    void everyDepthButAZonesLastIsTheNextBigArea() {
        for (long seed = 0; seed < SEEDS; seed++) {
            int areas = 0;
            for (int depth = 1; depth <= DEPTHS; depth++) {
                var at = Zones.of(seed, depth);
                assertEquals(at.last() ? OptionalInt.empty() : OptionalInt.of(++areas), at.area(), "depth " + depth);
            }
        }
    }

    @Test
    void openLandNeverRepeatsAndACastleEndsEachZone() {
        var lands = new HashSet<Terrain>();
        for (long seed = 0; seed < SEEDS; seed++) {
            Terrain last = null;
            for (int depth = 1; depth <= DEPTHS; depth++) {
                var at = Zones.of(seed, depth);
                if (at.place() >= at.length() - 1) {
                    assertSame(Terrains.CASTLE, at.terrain());
                    continue;
                }
                assertNotSame(Terrains.CASTLE, at.terrain());
                assertNotSame(last, at.terrain(), "twice in a row, castles between them left out");
                last = at.terrain();
                lands.add(last);
            }
        }
        assertEquals(4, lands.size(), "every land comes up");
    }
}
