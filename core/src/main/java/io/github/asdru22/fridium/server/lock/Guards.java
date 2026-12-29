package io.github.asdru22.fridium.server.lock;

import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.level.MobCamps;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * The mobs in front of a door: the camp ({@link MobCamps}) of the mob marker nearest the door's marker. Distances are
 * straight lines, walls or not. Pure.
 */
public final class Guards {
    private Guards() {
    }

    /**
     * The guards of the door on marker {@code door} among the mob markers {@code mobs}; none if there are none. The
     * same whatever order the markers come in.
     */
    public static Set<Marker> of(List<Marker> mobs, Marker door) {
        return mobs.stream().min(Comparator.<Marker>comparingInt(m -> distance2(m, door))
            .thenComparingInt(Marker::f).thenComparingInt(Marker::g))
            .map(nearest -> MobCamps.around(nearest, mobs)).orElse(Set.of());
    }

    /**
     * Tiles between two markers, squared.
     */
    private static int distance2(Marker a, Marker b) {
        int df = a.f() - b.f(), dg = a.g() - b.g();
        return df * df + dg * dg;
    }
}
