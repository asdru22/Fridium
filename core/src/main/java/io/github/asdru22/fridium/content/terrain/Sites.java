package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.level.SpawnPool;

/**
 * The points of interest, which paths lead to from where heroes appear: camps of mobs, and chests. A map with too
 * little room gets fewer.
 *
 * @param spacing tiles between any two, and from where heroes appear, at least; keep it above the mobs' chase range by
 *                a few tiles, so camps are fought one at a time
 * @param camps   how many camps
 * @param minMobs fewest mobs in a camp, at least 1
 * @param maxMobs most mobs in a camp, at most {@link #CAMP_ROOM}
 * @param mobs    the pool camps' mobs are picked from
 * @param chests  how many chests
 * @param chest   what a chest gives
 */
public record Sites(int spacing, int camps, int minMobs, int maxMobs, SpawnPool mobs, int chests, LootTable chest) {
    /**
     * Tiles of a camp: 3 by 3.
     */
    public static final int CAMP_ROOM = 9;

    public Sites {
        if (spacing < 3) throw new IllegalArgumentException("sites " + spacing + " tiles apart");
        if (camps < 0 || chests < 0) throw new IllegalArgumentException(camps + " camps, " + chests + " chests");
        if (minMobs < 1 || maxMobs < minMobs || maxMobs > CAMP_ROOM)
            throw new IllegalArgumentException("camps of " + minMobs + ".." + maxMobs + " mobs");
        if (mobs == null || chest == null) throw new IllegalArgumentException("sites need mobs and a chest");
    }
}
