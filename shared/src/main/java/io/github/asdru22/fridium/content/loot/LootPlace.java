package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.route.ZoneDepth;
import io.github.asdru22.fridium.items.Rarity;

/**
 * What the place loot turns up at makes of it: the level its items have, and how rare they may be. Which items there
 * are is the same everywhere.
 *
 * @param level level of the items found there, from 1
 * @param best  the rarest that may be found there
 */
public record LootPlace(int level, Rarity best) {
    /**
     * A level that is no room of the run, such as the lobby or a map played on its own: as at the start of the run.
     */
    public static final LootPlace NO_ROOM = new LootPlace(1, Rarity.EPIC);

    public LootPlace {
        if (level < 1) throw new IllegalArgumentException("level " + level + " below 1");
    }

    /**
     * A room at {@code depth} (from 1), which is at {@code zone} in its zone: no legendary item is found in the first
     * one, but in its boss's chest ({@link #prize}).
     */
    public static LootPlace room(int depth, ZoneDepth zone) {
        return new LootPlace(depth, zone.zone() > 1 ? Rarity.LEGENDARY : Rarity.EPIC);
    }

    /**
     * What a boss's chest here may hold: legendary items too.
     */
    public LootPlace prize() {
        return new LootPlace(level, Rarity.LEGENDARY);
    }

    /**
     * Whether an item of {@code rarity} may be found here.
     */
    public boolean allows(Rarity rarity) {
        return rarity.compareTo(best) <= 0;
    }
}
