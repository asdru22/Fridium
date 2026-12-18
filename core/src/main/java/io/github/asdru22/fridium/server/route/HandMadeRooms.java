package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.RoomPlacement;
import io.github.asdru22.fridium.level.RoomTemplate;
import io.github.asdru22.fridium.random.Weighted;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * Rooms where a designer's map wins: a room some hand-made map may be ({@link RoomPlacement#allows}) and fits
 * ({@link RoomFit}, which checks what it holds) is one of those maps, picked by weight from the room's seed; it answers
 * no other room. A map is pinned by its id and a hash of its level ({@code map:<id>#<hash>}), so a room built from it
 * is rebuilt from it as long as its level is there unchanged, whatever maps were added or placements changed since.
 */
public final class HandMadeRooms implements RoomSource {
    private static final String PIN = "map:";
    private final Map<String, RoomTemplate> maps;
    private final Map<String, String> pins = new HashMap<>();

    /**
     * Rooms from {@code maps}, by id in the order given.
     */
    public HandMadeRooms(Map<String, RoomTemplate> maps) {
        this.maps = new LinkedHashMap<>(maps);
        this.maps.forEach((id, map) ->
            pins.put(id, PIN + id + "#" + Integer.toHexString(LevelFormat.writeCompact(map.level()).hashCode())));
    }

    @Override
    public Optional<BuiltRoom> answer(RoomRequest request) {
        var room = request.room();
        var fitting = maps.keySet().stream()
            .filter(id -> maps.get(id).placement().allows(room.depth(), room.spine()))
            .filter(id -> RoomFit.misfit(request, maps.get(id).level()).isEmpty()).toList();
        if (fitting.isEmpty()) return Optional.empty();
        var weighted = new Weighted<String>(fitting, id -> maps.get(id).placement().weight());
        return Optional.of(built(weighted.pick(new SplittableRandom(request.seed()))));
    }

    @Override
    public Optional<BuiltRoom> rebuild(RoomRequest request, String pin) {
        if (!pin.startsWith(PIN) || pin.lastIndexOf('#') < PIN.length()) return Optional.empty();
        var id = pin.substring(PIN.length(), pin.lastIndexOf('#'));
        return maps.containsKey(id) && pins.get(id).equals(pin) ? Optional.of(built(id)) : Optional.empty();
    }

    private BuiltRoom built(String id) {
        return new BuiltRoom(maps.get(id).level(), pins.get(id));
    }
}
