package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Ref;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.loot.LootTables;


/**
 * Brings a hand-made map to the depth it is met at, as one map serves every zone: a mob marker naming the pool
 * {@link #BOSS} is the place of the zone's boss, and a chest that names no table of its own gives what a chest of
 * such a room does ({@link RoomRequest#chest}). All else stays as the map has them. Pure.
 */
final class MapFill {
    /**
     * Raise it with any change that fills the same map for the same request differently, so a saved room's state, kept
     * by marker tile, is dropped rather than applied to other mobs.
     */
    static final int VERSION = 5;
    /**
     * Name of the pool of a place for the zone's boss. What the pool itself holds, a boss too, shows in the editor, and
     * appears where the map is played on its own.
     */
    static final String BOSS = "boss";

    private MapFill() {
    }

    /**
     * {@code map} as {@code request}'s room; the same map if there is nothing to fill.
     */
    static Level fill(Level map, RoomRequest request) {
        var boss = SpawnPool.only(request.zone().boss());
        var chest = LootTables.id(request.chest());
        var markers = map.markers().stream()
            .map(marker -> marker.names(Ref.POOL, BOSS) ? marker.naming(boss.name()) : marker).toList();
        var props = map.props().stream()
            .map(prop -> prop.names(Ref.TABLE, LootTables.CHEST_ID) ? prop.naming(chest) : prop).toList();
        if (markers.equals(map.markers()) && props.equals(map.props())) return map;

        var b = Level.builder(map.width(), map.height());
        for (int f = 0; f < map.width(); f++)
            for (int g = 0; g < map.height(); g++) b.column(f, g, map.column(f, g));
        for (var pool : map.pools()) if (!pool.name().equals(BOSS) && !pool.name().equals(boss.name())) b.pool(pool);
        if (markers.stream().anyMatch(marker -> marker.names(Ref.POOL, boss.name()))) b.pool(boss);
        markers.forEach(b::mark);
        props.forEach(b::place);
        return b.build();
    }
}
