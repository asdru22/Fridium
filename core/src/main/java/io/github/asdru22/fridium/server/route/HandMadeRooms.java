package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.level.LevelFormat;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Rooms where a designer's map wins: the spine room of a depth some hand-made map names ({@link Level#depth}) is one
 * of those maps that fits it ({@link RoomFit}), picked by the room's seed; it answers no other room. A map is pinned by
 * its id and a hash of its content ({@code map:<id>#<hash>}), so a room built from it is rebuilt from it as long as it
 * is there unchanged, whatever maps were added since.
 */
public final class HandMadeRooms implements RoomSource {
    private static final String PIN = "map:";
    private final Map<String, Level> maps;
    private final Map<String, String> pins = new HashMap<>();
    private final Map<Integer, List<String>> byDepth = new HashMap<>();

    /**
     * Rooms from those of {@code maps}, by id in the order given, that name a depth.
     */
    public HandMadeRooms(Map<String, Level> maps) {
        this.maps = new LinkedHashMap<>(maps);
        this.maps.forEach((id, map) -> {
            pins.put(id, PIN + id + "#" + Integer.toHexString(LevelFormat.writeCompact(map).hashCode()));
            if (map.depth() > 0) byDepth.computeIfAbsent(map.depth(), d -> new ArrayList<>()).add(id);
        });
    }

    @Override
    public Optional<BuiltRoom> answer(RoomRequest request) {
        var room = request.room();
        if (!room.spine()) return Optional.empty();
        var fitting = byDepth.getOrDefault(room.depth(), List.of()).stream()
            .filter(id -> RoomFit.misfit(request, maps.get(id)).isEmpty()).toList();
        if (fitting.isEmpty()) return Optional.empty();
        return Optional.of(built(fitting.get(new SplittableRandom(request.seed()).nextInt(fitting.size()))));
    }

    @Override
    public Optional<BuiltRoom> rebuild(RoomRequest request, String pin) {
        if (!pin.startsWith(PIN) || pin.lastIndexOf('#') < PIN.length()) return Optional.empty();
        var id = pin.substring(PIN.length(), pin.lastIndexOf('#'));
        return maps.containsKey(id) && pins.get(id).equals(pin) ? Optional.of(built(id)) : Optional.empty();
    }

    private BuiltRoom built(String id) {
        return new BuiltRoom(maps.get(id), pins.get(id));
    }
}
