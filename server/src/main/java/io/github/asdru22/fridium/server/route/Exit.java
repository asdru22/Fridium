package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.server.lock.DoorLock;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One way out of a room: which way it goes and the room it leads to. Each becomes a door of the room.
 *
 * @param to the room it leads to; null only for the entrance of a depth 1 spine room, which leads back to the lobby
 */
public record Exit(Way way, RoomId to) {
    /**
     * What a door of a room's map names to be this exit ({@link DoorPlan}): the way's name, and for a branch
     * door its branch number, as {@code "branch 2"}.
     */
    public String name() {
        return way == Way.BRANCH ? name(way, to.branch()) : way.id;
    }

    private static String name(Way way, int branch) {
        return way.id + " " + branch;
    }

    /**
     * Every name a door of a map may give, in the order the creative mode offers them: each way, a branch door once per
     * branch number up to {@link Route#MAX_BRANCHES}.
     */
    public static List<String> names() {
        var names = new ArrayList<String>();
        for (var way : Way.values()) {
            if (way != Way.BRANCH) names.add(way.id);
            else for (int n = 1; n <= Route.MAX_BRANCHES; n++) names.add(name(way, n));
        }
        return names;
    }

    /**
     * The way a map's door's {@code name} ({@link #name}) stands for, if it names one.
     */
    public static Optional<Way> wayNamed(String name) {
        if (name == null) return Optional.empty();
        var id = name.contains(" ") ? name.substring(0, name.indexOf(' ')) : name;
        for (var way : Way.values()) if (way.id.equals(id)) return Optional.of(way);
        return Optional.empty();
    }

    /**
     * Which way an exit goes.
     */
    public enum Way {
        /**
         * From the spine room to the next depth's, or from the campfire room to the boss's: one-way, as the rooms left
         * behind are forgotten.
         */
        MAIN("main", DoorLook.WOODEN, true, DoorLock.GUARDS),
        /**
         * The main exit of the boss's room, to the next depth: one-way too, but nothing of the fight is optional.
         */
        ONWARD("onward", DoorLook.WOODEN, true, DoorLock.ROOM_MOBS),
        /**
         * Of a spine room or the boss's, where the party arrives: it leads back to the room before (null, the lobby, at
         * depth 1) but never opens, as that room is forgotten.
         */
        ENTRANCE("entrance", DoorLook.GATE, false, DoorLock.NONE),
        /**
         * From the spine room into the first room of a side branch.
         */
        BRANCH("branch", DoorLook.TUNNEL, true, DoorLock.NONE),
        /**
         * From a branch room one room back toward the spine.
         */
        BACK("back", DoorLook.TUNNEL, true, DoorLock.ROOM_MOBS),
        /**
         * From a branch room one room on, deeper into the branch.
         */
        ON("on", DoorLook.TUNNEL, true, DoorLock.ROOM_MOBS),
        /**
         * From the last room of a branch longer than one room straight back to the spine room.
         */
        SHORTCUT("shortcut", DoorLook.TUNNEL, true, DoorLock.ROOM_MOBS);

        /**
         * Name a map's door gives.
         */
        public final String id;
        /**
         * How the door of this way looks: the way decides, never a check on the way where doors are drawn.
         */
        public final DoorLook look;
        /**
         * Whether holding the door takes the party through; false for a door that only marks where it arrives.
         */
        public final boolean opens;
        /**
         * Which mobs keep the door of this way shut: the way decides, never a check on the way or the room where doors
         * are locked.
         */
        public final DoorLock lock;

        Way(String id, DoorLook look, boolean opens, DoorLock lock) {
            this.id = id;
            this.look = look;
            this.opens = opens;
            this.lock = lock;
        }
    }
}
