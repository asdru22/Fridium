package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.props.Props;

import java.util.HashSet;
import java.util.List;

/**
 * Where everything in a big area is, whatever it is built of.
 *
 * @param sides the doors into side rooms, one per name of the {@link AreaOrder}
 * @param npcs  free tiles near the way from the entrance to the exit, one per NPC of the order
 */
public record AreaPlaces(DoorSpot entrance, DoorSpot exit, List<DoorSpot> sides, List<Camp.Mob> mobs,
                         List<Spot> chests, List<Spot> npcs) {
    /**
     * Builds {@code b}, whose tiles are laid, with everything on it, the doors named as {@code order} says.
     */
    public Level build(Level.Builder b, AreaOrder order) {
        if (sides.size() != order.sides().size())
            throw new IllegalStateException(sides.size() + " side doors for " + order.sides());
        if (npcs.size() != order.npcs().size())
            throw new IllegalStateException(npcs.size() + " places for " + order.npcs());
        // The door's own tile is taken, and heroes who come in other than through it start beside it.
        b.mark(new Marker(MarkerKind.HERO, entrance.front().f(), entrance.front().g()));
        b.place(entrance.door(order.entrance()));
        b.place(exit.door(order.exit()));
        for (int i = 0; i < sides.size(); i++) b.place(sides.get(i).door(order.sides().get(i)));
        mark(b, mobs);
        place(b, chests, order.chest());
        for (int i = 0; i < npcs.size(); i++)
            b.place(new PlacedProp(Props.NPC, npcs.get(i).f(), npcs.get(i).g(), order.npcs().get(i).id()));
        return b.build();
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
     * Places {@code chests}, giving {@code table}.
     */
    public static void place(Level.Builder b, List<Spot> chests, LootTable table) {
        for (var chest : chests) b.place(new PlacedProp(Props.CHEST, chest.f(), chest.g(), LootTables.id(table)));
    }
}
