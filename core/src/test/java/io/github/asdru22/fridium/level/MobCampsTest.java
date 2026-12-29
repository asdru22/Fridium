package io.github.asdru22.fridium.level;

import org.junit.jupiter.api.Test;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MobCampsTest {
    private static Marker mob(int f, int g) {
        return new Marker(MarkerKind.MOB, f, g, "orcs");
    }

    @Test
    void aCampIsChainedLinkByLinkWhicheverOfItsMobsIsAsked() {
        var camp = List.of(mob(10, 10), mob(13, 10), mob(15, 12));
        var mobs = List.of(mob(10, 10), mob(19, 12), mob(13, 10), mob(15, 12), mob(10, 14));
        for (var one : camp) assertEquals(Set.copyOf(camp), MobCamps.around(one, mobs));
        assertEquals(Set.of(mob(10, 14)), MobCamps.around(mob(10, 14), mobs), "4 tiles from the nearest");
    }
}
