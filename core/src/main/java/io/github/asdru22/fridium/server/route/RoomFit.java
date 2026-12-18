package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.MarkerKind;

import java.util.Optional;

/**
 * Whether a level fits the room it was built for: every exit that opens gets a door ({@link DoorPlan}), a spine room
 * whose doors name exits names its main exit, and the level holds exactly what the route says the room holds
 * ({@link Content#in}). The entrance needs no door: a map made before it existed still fits, and heroes arrive as the
 * map says. Pure.
 */
public final class RoomFit {
    private RoomFit() {
    }

    /**
     * Why {@code level} does not fit {@code request}, or empty if it does.
     */
    public static Optional<String> misfit(RoomRequest request, Level level) {
        var doors = level.markers(MarkerKind.DOOR);
        boolean naming = doors.stream().anyMatch(door -> Exit.wayNamed(door.ref()).isPresent());
        if (request.room().spine() && naming && doors.stream().noneMatch(door -> Exit.Way.MAIN.id.equals(door.ref())))
            return Optional.of("its doors name exits, but none " + Exit.Way.MAIN.id);
        var placed = DoorPlan.of(request.exits(), doors).values();
        for (var exit : request.exits())
            if (exit.way().opens && !placed.contains(exit)) return Optional.of("no door for " + exit.name());
        for (var content : Content.ALL)
            if (content.in(level) != request.contents().has(content))
                return Optional.of((content.in(level) ? "holds " : "lacks ") + content.id() + ", but the room holds "
                    + request.contents());
        return Optional.empty();
    }
}
