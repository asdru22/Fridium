package io.github.asdru22.fridium.level.area;

import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.terrain.AreaSize;

import java.util.List;

/**
 * What the run asks of a terrain for one of its big areas, beside a seed.
 *
 * @param depth    decides how big it is ({@link AreaSize}) and which mobs it holds
 * @param entrance name of the door the party arrives at
 * @param exit     name of the door on to the next depth, across the area from the entrance, with guards before it
 * @param sides    names of the doors into side rooms, a door each
 * @param chest    what each chest gives
 * @param npcs     who stands beside the way from the entrance to the exit, apart from each other; two at most fit
 */
public record AreaOrder(int depth, String entrance, String exit, List<String> sides, LootTable chest,
                        List<NpcDef> npcs) {
    public AreaOrder {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth);
        if (entrance == null || exit == null || chest == null)
            throw new IllegalArgumentException("an area needs an entrance, an exit and a chest");
        sides = List.copyOf(sides);
        npcs = List.copyOf(npcs);
    }

    public AreaSize size() {
        return AreaSize.at(depth);
    }
}
