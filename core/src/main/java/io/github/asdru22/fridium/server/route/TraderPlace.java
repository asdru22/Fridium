package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.area.Spot;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

/**
 * Where a trader stands in a campfire room: found on the room's level, so any map with a campfire has a place, hand-made
 * or generated, and none has to say it. What {@link io.github.asdru22.fridium.level.area.BigArea#npc} is for a big area.
 * Pure.
 */
public final class TraderPlace {
    private TraderPlace() {
    }

    /**
     * The bare floor tile nearest the campfire of {@code level} with nothing the map placed on it or on the tiles around
     * it, walked to from the campfire on level ground; the same for the same level. Empty for a level with no campfire,
     * or none so free.
     */
    public static Optional<Spot> byCampfire(Level level) {
        var fires = level.markers(MarkerKind.CAMPFIRE);
        if (fires.isEmpty()) return Optional.empty();
        var fire = new Spot(fires.getFirst().f(), fires.getFirst().g());
        var reached = new HashSet<>(List.of(fire));
        var next = new ArrayDeque<>(reached);
        while (!next.isEmpty()) {
            var at = next.remove();
            for (var to : List.of(new Spot(at.f() + 1, at.g()), new Spot(at.f() - 1, at.g()),
                new Spot(at.f(), at.g() + 1), new Spot(at.f(), at.g() - 1)))
                if (level.inside(to.f(), to.g()) && !level.solid(to.f(), to.g())
                    && level.top(to.f(), to.g()) == level.top(fire.f(), fire.g()) && reached.add(to)) next.add(to);
        }
        return reached.stream().filter(spot -> free(level, spot))
            .min(Comparator.<Spot>comparingInt(spot -> distance2(spot, fire)).thenComparingInt(Spot::f)
                .thenComparingInt(Spot::g));
    }

    private static boolean free(Level level, Spot spot) {
        return level.deco(spot.f(), spot.g()) == null && level.markers().stream()
            .allMatch(m -> Math.max(Math.abs(m.f() - spot.f()), Math.abs(m.g() - spot.g())) > 1);
    }

    /**
     * Tiles between two spots, squared.
     */
    private static int distance2(Spot a, Spot b) {
        int df = a.f() - b.f(), dg = a.g() - b.g();
        return df * df + dg * dg;
    }
}
