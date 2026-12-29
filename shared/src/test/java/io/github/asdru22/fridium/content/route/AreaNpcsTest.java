package io.github.asdru22.fridium.content.route;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AreaNpcsTest {
    @Test
    void theMerchantComesEveryBigAreaTheOthersTakeTurnsAndNobodyInAZonesLastDepth() {
        for (long seed = 0; seed < 50; seed++) {
            int areas = 0;
            for (int depth = 1; depth <= 40; depth++) {
                var at = Zones.of(seed, depth);
                if (at.last()) {
                    assertEquals(List.of(), AreaNpcs.in(at));
                    continue;
                }
                areas++;
                assertTrue(AreaNpcs.in(at).contains(ContentKind.MERCHANT), "depth " + depth);
                assertEquals(areas % 2 == 1, AreaNpcs.in(at).contains(ContentKind.ENCHANTER), "depth " + depth);
                assertEquals(areas % 2 == 0, AreaNpcs.in(at).contains(ContentKind.BLACKSMITH), "depth " + depth);
                assertEquals(2, AreaNpcs.in(at).size(), "depth " + depth);
            }
        }
    }
}
