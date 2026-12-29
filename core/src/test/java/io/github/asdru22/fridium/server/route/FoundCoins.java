package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.SpawnPool;

import java.util.stream.LongStream;

/**
 * For tests: the coins one player finds in a depth of a run, counted on its real rooms: every mob the maps place there,
 * side rooms and bosses included, at the middle of what each drops. Mobs a boss calls drop none, and what a player sells
 * is not found. Every player gets coins of its own from every mob, so the size of the party does not matter.
 */
public final class FoundCoins {
    /**
     * Games the average is taken over: every kind of land, and depths that do and do not end a zone.
     */
    private static final int SEEDS = 48;
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());

    private FoundCoins() {
    }

    /**
     * The coins of {@code depth}, on average over many games.
     */
    public static double average(int depth) {
        return LongStream.range(0, SEEDS).parallel().mapToDouble(seed -> in(seed, depth)).sum() / SEEDS;
    }

    /**
     * The coins of {@code depth} in the game of {@code seed}.
     */
    public static double in(long seed, int depth) {
        var route = Route.of(seed, depth);
        return route.rooms().stream().map(room -> ROOMS.build(RoomRequest.of(room, route, seed), null).level())
            .mapToDouble(level -> level.markers(MarkerKind.MOB).stream().mapToDouble(at -> of(level.pool(at.ref()))).sum())
            .sum();
    }

    private static double of(SpawnPool pool) {
        double coins = 0, weights = 0;
        for (var entry : pool.entries()) {
            coins += entry.weight() * of(entry.enemy());
            weights += entry.weight();
        }
        return coins / weights;
    }

    private static double of(EnemyDef mob) {
        return (mob.coins().min() + mob.coins().max()) / 2.0;
    }
}
