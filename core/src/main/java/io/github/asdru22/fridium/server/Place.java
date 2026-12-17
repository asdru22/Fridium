package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.server.route.DoorPlan;
import io.github.asdru22.fridium.server.route.RoomId;
import io.github.asdru22.fridium.server.route.Route;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Where a {@link Match} plays: its level, which room of the run it is, and the room each door marker leads to.
 *
 * @param map   id of the hand-made map the level was loaded from, null for a room of the run or a map only in memory
 * @param room  the room of the run it is, null for the level the game starts on (the lobby, a playtested map)
 * @param doors the door markers that get a door, each with the room it leads to, in marker order
 */
record Place(String map, RoomId room, Level level, Map<Marker, RoomId> doors) {
    Place {
        doors = Collections.unmodifiableMap(new LinkedHashMap<>(doors));
    }

    /**
     * The level the game starts on, loaded from the map with id {@code map} (null for one only in memory): every door
     * leads into the run, to {@code entry}.
     */
    static Place start(String map, Level level, RoomId entry) {
        var doors = new LinkedHashMap<Marker, RoomId>();
        for (var door : level.markers(MarkerKind.DOOR)) doors.put(door, entry);
        return new Place(map, null, level, doors);
    }

    /**
     * {@code room} of {@code route}, built as {@code level}: its doors are the room's exits ({@link DoorPlan}).
     */
    static Place room(RoomId room, Level level, Route route) {
        var doors = new LinkedHashMap<Marker, RoomId>();
        DoorPlan.of(route.exits(room), level.markers(MarkerKind.DOOR)).forEach((door, exit) -> doors.put(door, exit.to()));
        return new Place(null, room, level, doors);
    }

    /**
     * Where heroes coming from {@code from} (null for the level the game starts on) appear: on the doors leading back
     * there, else as {@link Level#arrivals} says.
     */
    Array<Vector2> arrivals(RoomId from) {
        var back = new Array<Vector2>();
        doors.forEach((door, to) -> {
            if (from != null && Objects.equals(to, from)) back.add(new Vector2(door.f(), door.g()));
        });
        return back.isEmpty() ? level.arrivals() : back;
    }
}
