package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.server.route.Contents;
import io.github.asdru22.fridium.server.route.DoorPlan;
import io.github.asdru22.fridium.server.route.Exit;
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
 * @param doors the door markers that get a door, each with the exit it is, in marker order
 * @param route the route of the room's depth, null on the level the game starts on: what a branch door's first room
 *              holds comes from it
 */
record Place(String map, RoomId room, Level level, Map<Marker, Exit> doors, Route route) {
    Place {
        doors = Collections.unmodifiableMap(new LinkedHashMap<>(doors));
    }

    Place(String map, RoomId room, Level level, Map<Marker, Exit> doors) {
        this(map, room, level, doors, null);
    }

    /**
     * The level the game starts on, loaded from the map with id {@code map} (null for one only in memory): every door
     * leads into the run, to {@code entry}.
     */
    static Place start(String map, Level level, RoomId entry) {
        var doors = new LinkedHashMap<Marker, Exit>();
        for (var door : level.markers(MarkerKind.DOOR)) doors.put(door, new Exit(Exit.Way.MAIN, entry));
        return new Place(map, null, level, doors);
    }

    /**
     * {@code room} of {@code route}, built as {@code level}: its doors are the room's exits ({@link DoorPlan}).
     */
    static Place room(RoomId room, Level level, Route route) {
        var doors = new LinkedHashMap<Marker, Exit>();
        DoorPlan.of(route.exits(room), level.markers(MarkerKind.DOOR)).forEach(doors::put);
        return new Place(null, room, level, doors, route);
    }

    /**
     * What the room {@code exit} leads to holds, for a door into a branch, whose label says; null for any other door.
     */
    Contents holds(Exit exit) {
        return route != null && exit.way() == Exit.Way.BRANCH ? route.contents(exit.to()) : null;
    }

    /**
     * Where heroes coming from {@code from} (null for the level the game starts on) appear: on the doors leading back
     * there, else on the entrance (a spine room's, where the party comes from the depth before or the lobby), else as
     * {@link Level#arrivals} says.
     */
    Array<Vector2> arrivals(RoomId from) {
        var back = new Array<Vector2>();
        var entrance = new Array<Vector2>();
        doors.forEach((door, exit) -> {
            var at = new Vector2(door.f(), door.g());
            if (exit.way() == Exit.Way.ENTRANCE) entrance.add(at);
            else if (from != null && Objects.equals(exit.to(), from)) back.add(at);
        });
        if (!back.isEmpty()) return back;
        return entrance.isEmpty() ? level.arrivals() : entrance;
    }
}
