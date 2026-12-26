package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.loot.LootTiers;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.SpawnPool;
import io.github.asdru22.fridium.level.area.AreaPlaces;
import io.github.asdru22.fridium.level.area.Camp;
import io.github.asdru22.fridium.level.area.Spot;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Brings a hand-made map to the depth it is met at, as one map serves every zone: its mob markers naming the pool
 * {@link #GROUPS} are the places of the depth's fight ({@link Fight}), which takes as many as it has mobs, and a chest
 * marker that names no table of its own gives the depth's tier. All other markers stay as the map has them. Pure.
 */
final class MapFill {
    /**
     * Raise it with any change that fills the same map for the same request differently, so a saved room's state, kept
     * by marker tile, is dropped rather than applied to other mobs.
     */
    static final int VERSION = 1;
    /**
     * Name of the pool of a place for the depth's own mobs. What the pool itself holds shows in the editor, and appears
     * where the map is played on its own.
     */
    static final String GROUPS = "groups";

    private MapFill() {
    }

    /**
     * {@code map} as {@code request}'s room; the same map if there is nothing to fill.
     */
    static Level fill(Level map, RoomRequest request) {
        var places = new ArrayList<Spot>();
        var chests = new ArrayList<Spot>();
        var kept = new ArrayList<Marker>();
        for (var marker : map.markers()) {
            if (marker.names(MarkerKind.Ref.POOL, GROUPS)) places.add(new Spot(marker.f(), marker.g()));
            else if (marker.names(MarkerKind.Ref.TABLE, LootTables.CHEST_ID)) chests.add(new Spot(marker.f(), marker.g()));
            else kept.add(marker);
        }
        var table = LootTiers.of(request.room().depth()).chest();
        if (places.isEmpty() && (chests.isEmpty() || LootTables.id(table).equals(LootTables.CHEST_ID))) return map;

        var mobs = places.isEmpty() ? List.<Camp.Mob>of()
            : mobs(places, request.room(), new SplittableRandom(Seeds.of(request.seed(), "fill")));
        var b = Level.builder(map.width(), map.height());
        for (int f = 0; f < map.width(); f++)
            for (int g = 0; g < map.height(); g++) b.column(f, g, map.column(f, g)).deco(f, g, map.deco(f, g));
        var added = mobs.stream().map(mob -> SpawnPool.only(mob.enemy()).name()).toList();
        for (var pool : map.pools()) if (!pool.name().equals(GROUPS) && !added.contains(pool.name())) b.pool(pool);
        kept.forEach(b::mark);
        AreaPlaces.mark(b, mobs);
        AreaPlaces.mark(b, chests, table);
        return b.build();
    }

    /**
     * The fight of {@code room} on {@code places}, without the groups there is no place left for.
     */
    private static List<Camp.Mob> mobs(List<Spot> places, RoomId room, SplittableRandom rng) {
        var groups = new ArrayList<>(Fight.groups(room, rng));
        while (groups.stream().mapToInt(group -> group.size()).sum() > places.size()) groups.removeLast();
        return Camp.set(groups, places, rng);
    }
}
