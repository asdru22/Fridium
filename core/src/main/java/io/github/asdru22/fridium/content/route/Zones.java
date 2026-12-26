package io.github.asdru22.fridium.content.route;

import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.terrain.Span;
import io.github.asdru22.fridium.content.terrain.Terrain;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.random.Seeds;

import java.util.List;
import java.util.OptionalInt;
import java.util.SplittableRandom;

/**
 * Splits the depths of a run into zones of {@link #LENGTH} depths each. All but the last depth of a zone are big areas:
 * open land, never the same one twice in a row, not even with a stronghold or the end of a zone in between, then the
 * zone's stronghold. The last depth is the campfire room and the boss's room, so it counts as no big area. Follows
 * from the game's seed and the depth alone. Pure.
 */
public final class Zones {
    /**
     * Depths in a zone.
     */
    public static final Span LENGTH = new Span(4, 6);

    private Zones() {
    }

    /**
     * What zone {@code number}, from 1, is made of: always grass and castles and the same boss, until there is another kind. Not a
     * constant: this class may load while the {@link Terrains} are still being made.
     */
    private static ZoneDef def(int number) {
        return new ZoneDef(List.of(Terrains.MEADOW, Terrains.FOREST, Terrains.HILLS, Terrains.ROCKY), Terrains.CASTLE,
            Enemies.ORC_WARLORD);
    }

    /**
     * Where {@code depth} (from 1) is in the game of {@code seed}.
     *
     * @throws IllegalArgumentException if {@code depth} is below 1
     */
    public static ZoneDepth of(long seed, int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth);
        Terrain land = null;
        // From the first zone on, as where one starts and which land is not next follow from those before.
        for (int zone = 1, before = 0; ; zone++) {
            var def = def(zone);
            int length = LENGTH.roll(new SplittableRandom(Seeds.of(seed, "zone", zone)));
            for (int place = 1; place <= length; place++) {
                int at = before + place;
                boolean open = place < length - 1;
                if (open) land = next(def, land, new SplittableRandom(Seeds.of(seed, "land", at)));
                // Every zone before this one had one depth that is no big area.
                if (at == depth) return new ZoneDepth(zone, place, length,
                    place == length ? OptionalInt.empty() : OptionalInt.of(at - (zone - 1)),
                    open ? land : def.stronghold(), def.boss());
            }
            before += length;
        }
    }

    /**
     * One of the lands of {@code zone} but {@code last}, which came before; null if none did.
     */
    private static Terrain next(ZoneDef zone, Terrain last, SplittableRandom rng) {
        var lands = zone.lands().stream().filter(land -> land != last).toList();
        return lands.get(rng.nextInt(lands.size()));
    }
}
