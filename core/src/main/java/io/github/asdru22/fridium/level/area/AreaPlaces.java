package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.SpawnPool;

import java.util.HashSet;
import java.util.List;

/**
 * Where everything in a big area is, whatever it is built of.
 *
 * @param sides the doors into side rooms, one per name of the {@link AreaOrder}
 */
public record AreaPlaces(DoorSpot entrance, DoorSpot exit, List<DoorSpot> sides, List<Camp.Mob> mobs,
                         List<Spot> chests, Spot npc) {
    /**
     * Builds {@code b}, whose tiles are laid, with a marker for everything, the doors named as {@code order} says.
     */
    public BigArea build(Level.Builder b, AreaOrder order) {
        if (sides.size() != order.sides().size())
            throw new IllegalStateException(sides.size() + " side doors for " + order.sides());
        // The door's own tile is taken, and heroes who come in other than through it start beside it.
        b.mark(new Marker(MarkerKind.HERO, entrance.front().f(), entrance.front().g()));
        b.mark(entrance.marker(order.entrance()));
        b.mark(exit.marker(order.exit()));
        for (int i = 0; i < sides.size(); i++) b.mark(sides.get(i).marker(order.sides().get(i)));
        mark(b, mobs);
        mark(b, chests, order.chest());
        return new BigArea(b.build(), npc);
    }

    /**
     * Marks {@code mobs}, each with a pool of its own kind alone.
     */
    public static void mark(Level.Builder b, List<Camp.Mob> mobs) {
        var pools = new HashSet<String>();
        for (var mob : mobs) {
            var pool = SpawnPool.only(mob.enemy());
            if (pools.add(pool.name())) b.pool(pool);
            b.mark(new Marker(MarkerKind.MOB, mob.at().f(), mob.at().g(), pool.name()));
        }
    }

    /**
     * Marks {@code chests}, giving {@code table}.
     */
    public static void mark(Level.Builder b, List<Spot> chests, LootTable table) {
        for (var chest : chests) b.mark(new Marker(MarkerKind.CHEST, chest.f(), chest.g(), LootTables.id(table)));
    }
}
