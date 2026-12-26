package io.github.asdru22.fridium.content.route;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AreaNpcsTest {
    @Test
    void theMerchantComesEverySecondBigAreaTheEnchanterEveryThirdAndNobodyInAZonesLastDepth() {
        for (long seed = 0; seed < 50; seed++) {
            int areas = 0;
            for (int depth = 1; depth <= 40; depth++) {
                var at = Zones.of(seed, depth);
                if (at.last()) {
                    assertEquals(List.of(), AreaNpcs.in(at));
                    continue;
                }
                areas++;
                assertEquals(areas % 2 == 0, AreaNpcs.in(at).contains(ContentKind.MERCHANT), "depth " + depth);
                assertEquals(areas % 3 == 0, AreaNpcs.in(at).contains(ContentKind.ENCHANTER), "depth " + depth);
            }
        }
    }
}
