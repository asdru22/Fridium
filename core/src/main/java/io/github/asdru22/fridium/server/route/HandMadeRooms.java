package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.RoomPlacement;
import io.github.asdru22.fridium.level.RoomTemplate;
import io.github.asdru22.fridium.random.Weighted;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

/**
 * The special rooms, which a designer's map is: a room of a kind maps are made for ({@link RoomKind#slot}) that some map
 * may be ({@link RoomPlacement#allows}) and fits ({@link RoomFit}, which checks what it holds) is one of those maps,
 * picked by weight from the room's seed and filled for its depth ({@link MapFill}); it answers no other room. A map is
 * pinned by its id and a hash of its level ({@code map:<id>#<hash>}), so a room built from it is rebuilt from it as long
 * as its level is there unchanged, whatever maps were added or placements changed since.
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
            pins.put(id, PIN + id + "#"
                + Integer.toHexString((MapFill.VERSION + LevelFormat.writeCompact(map.level())).hashCode())));
    }

    @Override
    public Optional<BuiltRoom> answer(RoomRequest request) {
        var slot = request.kind().slot();
        if (slot.isEmpty()) return Optional.empty();
        int depth = request.room().depth();
        var fitting = maps.keySet().stream()
            .filter(id -> maps.get(id).placement().allows(depth, slot.get()))
            .filter(id -> RoomFit.misfit(request, maps.get(id).level()).isEmpty()).toList();
        if (fitting.isEmpty()) return Optional.empty();
        var weighted = new Weighted<String>(fitting, id -> maps.get(id).placement().weight());
        return Optional.of(built(weighted.pick(new SplittableRandom(request.seed())), request));
    }

    @Override
    public Optional<BuiltRoom> rebuild(RoomRequest request, String pin) {
        if (!pin.startsWith(PIN) || pin.lastIndexOf('#') < PIN.length()) return Optional.empty();
        var id = pin.substring(PIN.length(), pin.lastIndexOf('#'));
        return maps.containsKey(id) && pins.get(id).equals(pin) ? Optional.of(built(id, request)) : Optional.empty();
    }

    private BuiltRoom built(String id, RoomRequest request) {
        return new BuiltRoom(MapFill.fill(maps.get(id).level(), request), pins.get(id));
    }
}
