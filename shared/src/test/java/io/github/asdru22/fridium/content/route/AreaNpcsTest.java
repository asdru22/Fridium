package io.github.asdru22.fridium.content.route;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AreaNpcsTest {
    @Test
    void theMerchantComesEveryBigAreaTheEnchanterEveryOtherAndNobodyInAZonesLastDepth() {
        for (long seed = 0; seed < 50; seed++) {
            int areas = 0;
            for (int depth = 1; depth <= 40; depth++) {
                var at = Zones.of(seed, depth);
                if (at.last()) {
                    assertEquals(List.of(), AreaNpcs.in(at));
                    continue;
                }
                areas++;
                var due = areas % 2 == 1 ? List.of(ContentKind.MERCHANT, ContentKind.ENCHANTER) : List.of(ContentKind.MERCHANT);
                assertEquals(due, AreaNpcs.in(at), "depth " + depth);
            }
        }
    }

    @Test
    void theBlacksmithStandsInNoBigAreaButInEveryCampfireRoom() {
        for (long seed = 0; seed < 50; seed++)
            for (int depth = 1; depth <= 40; depth++)
                assertFalse(AreaNpcs.in(Zones.of(seed, depth)).contains(ContentKind.BLACKSMITH), "depth " + depth);
        for (var odds : RouteTunings.CAMPFIRE_ROOM) assertTrue(odds.holds().contains(ContentKind.BLACKSMITH));
    }
}
