package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.terrain.Terrain;

import java.util.OptionalInt;

/**
 * Where in its zone a depth is, and what its spine room is made of.
 *
 * @param zone    number of the zone, from 1
 * @param place   which depth of the zone it is, from 1
 * @param length  how many depths the zone has
 * @param area    which big area of the whole run it is, from 1; empty for the zone's last depth, which is none: it is
 *                for the campfire room and the boss
 * @param terrain what its spine room is made of
 */
public record ZoneDepth(int zone, int place, int length, OptionalInt area, Terrain terrain) {
    /**
     * Whether it is the zone's last depth.
     */
    public boolean last() {
        return place == length;
    }
}
