package io.github.asdru22.fridium.server.route;


import io.github.asdru22.fridium.content.level.Marker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Which door marker of a room's map is which of the room's {@link Exit}s. A marker naming an exit ({@link Exit#name})
 * is that exit; the other exits go to the other markers in marker order, so a map whose doors name nothing in
 * particular still works. A marker left over gets no door, and an exit left over no way out. An exit that does not
 * open (the entrance) takes only a marker that names it: a map made before it existed keeps its other doors. Pure.
 */
public final class DoorPlan {
    private DoorPlan() {
    }

    /**
     * Each of {@code doors} that gets an exit of {@code exits}, with it, in marker order.
     */
    public static Map<Marker, Exit> of(List<Exit> exits, List<Marker> doors) {
        var left = new ArrayList<>(exits);
        var named = new LinkedHashMap<Marker, Exit>();
        for (var door : doors)
            for (var exit : left)
                if (exit.name().equals(door.ref())) {
                    named.put(door, exit);
                    left.remove(exit);
                    break;
                }
        var plan = new LinkedHashMap<Marker, Exit>();
        for (var door : doors) {
            var exit = named.get(door);
            if (exit == null) exit = left.stream().filter(e -> e.way().opens).findFirst().orElse(null);
            if (exit != null) left.remove(exit);
            if (exit != null) plan.put(door, exit);
        }
        return Collections.unmodifiableMap(plan);
    }
}
