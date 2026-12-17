package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

/**
 * Rooms where a designer's map wins: the spine room of a depth some hand-made map names ({@link Level#depth}) is that
 * map, picked by the room's seed when several name the depth; every other room is left to another builder. A map's
 * doors become the room's exits as {@link DoorPlan} says, so it best has one per exit, the main exit among them, or the
 * party may find no way on. What the map holds is its own: the room's {@link Route#contents} add nothing to it.
 */
public final class HandMadeRooms implements RoomLevels {
    private final Map<Integer, List<Level>> byDepth = new HashMap<>();
    private final RoomLevels others;

    /**
     * Rooms from those of {@code maps} that name a depth, the rest from {@code others}.
     */
    public HandMadeRooms(Collection<Level> maps, RoomLevels others) {
        for (var map : maps)
            if (map.depth() > 0) byDepth.computeIfAbsent(map.depth(), d -> new ArrayList<>()).add(map);
        this.others = others;
    }

    @Override
    public Level build(RoomId room, Route route, long seed) {
        var maps = room.spine() ? byDepth.get(room.depth()) : null;
        if (maps == null) return others.build(room, route, seed);
        return maps.get(new SplittableRandom(seed).nextInt(maps.size()));
    }
}
