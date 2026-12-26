package io.github.asdru22.fridium.server.lock;

import io.github.asdru22.fridium.level.Marker;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The group of mobs in front of a door: the mob marker nearest the door's marker, and every mob marker chained to it,
 * each within {@link #CHAIN} tiles of another of the group. Distances are straight lines, walls or not. Pure.
 */
public final class Guards {
    /**
     * Tiles, centre to centre, between two markers of one group, at most.
     */
    static final int CHAIN = 3;

    private Guards() {
    }

    /**
     * The guards of the door on marker {@code door} among the mob markers {@code mobs}; none if there are none. The
     * same whatever order the markers come in.
     */
    public static Set<Marker> of(List<Marker> mobs, Marker door) {
        var guards = new HashSet<Marker>();
        var nearest = mobs.stream().min(Comparator.<Marker>comparingInt(m -> distance2(m, door))
            .thenComparingInt(Marker::f).thenComparingInt(Marker::g));
        if (nearest.isEmpty()) return guards;
        var next = new ArrayDeque<Marker>();
        next.add(nearest.get());
        guards.add(nearest.get());
        while (!next.isEmpty()) {
            var from = next.remove();
            for (var mob : mobs)
                if (distance2(from, mob) <= CHAIN * CHAIN && guards.add(mob)) next.add(mob);
        }
        return Set.copyOf(guards);
    }

    /**
     * Tiles between two markers, squared.
     */
    private static int distance2(Marker a, Marker b) {
        int df = a.f() - b.f(), dg = a.g() - b.g();
        return df * df + dg * dg;
    }
}
