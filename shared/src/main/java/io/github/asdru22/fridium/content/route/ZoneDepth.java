package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.content.terrain.Terrain;

import java.util.OptionalInt;

/**
 * Where in its zone a depth is, and what its big area is made of.
 *
 * @param zone    number of the zone, from 1
 * @param place   which depth of the zone it is, from 1
 * @param length  how many depths the zone has
 * @param area    which big area of the whole run it is, from 1; empty for the zone's last depth, which has none
 *                but the campfire room and the boss's room
 * @param terrain what its big area is made of; for the zone's last depth, which has none, the zone's stronghold
 * @param boss    the zone's boss, who waits in its last room
 */
public record ZoneDepth(int zone, int place, int length, OptionalInt area, Terrain terrain,
                        EnemyDef boss) {
    /**
     * Whether it is the zone's last depth.
     */
    public boolean last() {
        return place == length;
    }
}
