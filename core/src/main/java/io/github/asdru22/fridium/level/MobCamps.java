package io.github.asdru22.fridium.level;

import io.github.asdru22.fridium.content.level.Marker;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Which mob markers of a level belong together: those chained to each other, each within {@link #CHAIN} tiles of another
 * of the camp. Distances are straight lines, walls or not. From the markers alone, so a room rebuilt after a reload has
 * the same camps. Pure.
 */
public final class MobCamps {
    /**
     * Tiles, centre to centre, between two markers of one camp, at most.
     */
    public static final int CHAIN = 3;

    private MobCamps() {
    }

    /**
     * The camp of {@code one} among the mob markers {@code mobs}, itself included. The same whatever order the markers
     * come in.
     */
    public static Set<Marker> around(Marker one, List<Marker> mobs) {
        var camp = new HashSet<Marker>();
        var next = new ArrayDeque<Marker>();
        next.add(one);
        camp.add(one);
        while (!next.isEmpty()) {
            var from = next.remove();
            for (var mob : mobs) if (near(from, mob) && camp.add(mob)) next.add(mob);
        }
        return Set.copyOf(camp);
    }

    private static boolean near(Marker a, Marker b) {
        int df = a.f() - b.f(), dg = a.g() - b.g();
        return df * df + dg * dg <= CHAIN * CHAIN;
    }
}
