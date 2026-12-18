package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.entities.DoorLook;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * One way out of a room: which way it goes and the room it leads to. Each becomes a door of the room.
 */
public record Exit(Way way, RoomId to) {
    /**
     * What a door marker of a room's map names to be this exit ({@link DoorPlan}): the way's name, and for a branch
     * door its branch number, as {@code "branch 2"}.
     */
    public String name() {
        return way == Way.BRANCH ? way.id + " " + to.branch() : way.id;
    }

    /**
     * Every name a door marker may give, in the order the creative mode offers them: each way, a branch door once per
     * branch number up to {@link Route#MAX_BRANCHES}.
     */
    public static List<String> names() {
        var names = new ArrayList<String>();
        for (var way : Way.values()) {
            if (way != Way.BRANCH) names.add(way.id);
            else for (int n = 1; n <= Route.MAX_BRANCHES; n++) names.add(new Exit(way, new RoomId(1, n, 1)).name());
        }
        return names;
    }

    /**
     * The way a door marker's {@code name} ({@link #name}) stands for, if it names one.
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
         * From the spine room to the next depth's: one-way, as the depth left behind is forgotten.
         */
        MAIN("main", DoorLook.GATE),
        /**
         * From the spine room into the first room of a side branch.
         */
        BRANCH("branch", DoorLook.WOODEN),
        /**
         * From a branch room one room back toward the spine.
         */
        BACK("back", DoorLook.WOODEN),
        /**
         * From a branch room one room on, deeper into the branch.
         */
        ON("on", DoorLook.WOODEN),
        /**
         * From the last room of a branch longer than one room straight back to the spine room.
         */
        SHORTCUT("shortcut", DoorLook.WOODEN);

        /**
         * Name in a door marker.
         */
        public final String id;
        /**
         * How the door of this way looks: the way decides, never a check on the way where doors are drawn.
         */
        public final DoorLook look;

        Way(String id, DoorLook look) {
            this.id = id;
            this.look = look;
        }
    }
}
