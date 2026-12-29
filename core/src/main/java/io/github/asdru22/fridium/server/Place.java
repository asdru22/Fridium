package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.server.route.DoorPlan;
import io.github.asdru22.fridium.server.route.Exit;
import io.github.asdru22.fridium.server.route.Route;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Where a {@link Match} plays: its level, which room of the run it is, and the room each door marker leads to.
 *
 * @param room  the room of the run it is, null for the level the game starts on (the lobby, a playtested map)
 * @param doors the door markers that get a door, each with the exit it is, in marker order
 * @param route the route of the room's depth, null on the level the game starts on
 * @param rules how the level differs from others, such as whether its dead respawn
 */
record Place(RoomId room, Level level, Map<Marker, Exit> doors, Route route, LevelRules rules) {
    Place {
        doors = Collections.unmodifiableMap(new LinkedHashMap<>(doors));
    }

    /**
     * A place of no route, with the rules of a room of the run.
     */
    Place(RoomId room, Level level, Map<Marker, Exit> doors) {
        this(room, level, doors, null, LevelRules.RUN);
    }

    /**
     * The level the game starts on, played by {@code rules}: every door leads into the run, to {@code entry}.
     */
    static Place start(Level level, RoomId entry, LevelRules rules) {
        var doors = new LinkedHashMap<Marker, Exit>();
        for (var door : level.markers(MarkerKind.DOOR)) doors.put(door, new Exit(Exit.Way.MAIN, entry));
        return new Place(null, level, doors, null, rules);
    }

    /**
     * {@code room} of {@code route}, built as {@code level}: its doors are the room's exits ({@link DoorPlan}).
     */
    static Place room(RoomId room, Level level, Route route) {
        var doors = new LinkedHashMap<Marker, Exit>();
        DoorPlan.of(route.exits(room), level.markers(MarkerKind.DOOR)).forEach(doors::put);
        return new Place(room, level, doors, route, LevelRules.RUN);
    }

    /**
     * This place on a {@link Level#copy} of its level, for a match to change: the map may be played again.
     */
    Place onOwnLevel() {
        return new Place(room, level.copy(), doors, route, rules);
    }

    /**
     * The depth of the run being played, from 1; 0 for the level the game starts on, which is no room of the run.
     */
    int depth() {
        return room == null ? 0 : room.depth();
    }

    /**
     * What this place makes of the loot found in it. A room without its route counts as one of the first zone.
     */
    LootPlace loot() {
        if (room == null) return LootPlace.NO_ROOM;
        return route == null ? new LootPlace(room.depth(), LootPlace.NO_ROOM.best())
            : LootPlace.room(room.depth(), route.zone());
    }

    /**
     * What it makes of the loot in its chests: in a boss's room they are the prize.
     */
    LootPlace chestLoot() {
        return room != null && room.boss() ? loot().prize() : loot();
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
