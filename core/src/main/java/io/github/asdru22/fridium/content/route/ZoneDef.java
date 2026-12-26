package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.terrain.Terrain;

import java.util.List;

/**
 * A kind of zone: what the depths of one are made of.
 *
 * @param lands      what its first big areas are, one picked for each; at least two, as none comes twice in a row
 * @param stronghold what its last big area is, before the campfire room
 * @param boss       who waits in the boss's room at its end
 */
public record ZoneDef(List<Terrain> lands, Terrain stronghold, EnemyDef boss) {
    public ZoneDef {
        lands = List.copyOf(lands);
        if (lands.stream().distinct().count() < 2) throw new IllegalArgumentException("a zone needs two lands");
        if (stronghold == null) throw new IllegalArgumentException("a zone needs a stronghold");
        if (boss == null || !boss.boss()) throw new IllegalArgumentException("a zone needs a boss");
    }
}
