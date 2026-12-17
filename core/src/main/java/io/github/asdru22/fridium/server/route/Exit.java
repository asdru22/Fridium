package io.github.asdru22.fridium.server.route;

import java.util.ArrayList;
import java.util.List;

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
     * Which way an exit goes.
     */
    public enum Way {
        /**
         * From the spine room to the next depth's: one-way, as the depth left behind is forgotten.
         */
        MAIN("main"),
        /**
         * From the spine room into the first room of a side branch.
         */
        BRANCH("branch"),
        /**
         * From a branch room one room back toward the spine.
         */
        BACK("back"),
        /**
         * From a branch room one room on, deeper into the branch.
         */
        ON("on"),
        /**
         * From the last room of a branch longer than one room straight back to the spine room.
         */
        SHORTCUT("shortcut");

        /**
         * Name in a door marker.
         */
        public final String id;

        Way(String id) {
            this.id = id;
        }
    }
}
