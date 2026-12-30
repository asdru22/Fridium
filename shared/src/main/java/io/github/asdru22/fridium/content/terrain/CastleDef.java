package io.github.asdru22.fridium.content.terrain;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.castle.CastleGenerator;

/**
 * A kind of castle to generate levels of: one way of halls from a first room to a last one with the door out, and side
 * rooms off it. Everything {@link CastleGenerator} needs beside a seed. Sizes are tiles of floor.
 *
 * @param id         name it is launched by
 * @param halls      halls on the way, between the first and the last room
 * @param hallLength how long a hall is, the way it is entered
 * @param hallWidth  how wide a hall is
 * @param end        how long and how wide the last room is, each
 * @param sides      side rooms in all
 * @param sideSize   how long and how wide a side room is, each
 * @param deeper     chance a side room hangs off another side room instead of a hall, 0 to 1
 * @param loops      most passages that join a side room to a second room, so there is more than one way on
 * @param passage    how long a passage between two rooms is
 * @param garrison   the mobs
 * @param fittings   the vases and spikes
 * @param chest      what a chest gives: one is in the last room, the others in side rooms that lead nowhere else
 */
public record CastleDef(String id, Span halls, Span hallLength, Span hallWidth, Span end, Span sides, Span sideSize,
                        double deeper, int loops, Span passage, Garrison garrison, Fittings fittings,
                        LootTable chest) implements Terrain {
    /**
     * Tiles of floor across the smallest room: a passage is 3 wide, and a camp stands beside it.
     */
    private static final int MIN_ROOM = 5;
    /**
     * Tiles of the shortest passage: the edges of the rooms it joins.
     */
    private static final int MIN_PASSAGE = 2;

    public CastleDef {
        for (var size : new Span[]{hallLength, hallWidth, end, sideSize})
            if (size.min() < MIN_ROOM) throw new IllegalArgumentException("castle " + id + " has rooms of " + size);
        if (passage.min() < MIN_PASSAGE) throw new IllegalArgumentException("castle " + id + " has passages of " + passage);
        if (halls.min() < 1) throw new IllegalArgumentException("castle " + id + " has " + halls + " halls");
        if (!(deeper >= 0 && deeper <= 1) || loops < 0)
            throw new IllegalArgumentException("castle " + id + " deeper " + deeper + ", loops " + loops);
        if (garrison == null || fittings == null || chest == null) throw new IllegalArgumentException("castle " + id + " needs mobs, fittings and a chest");
    }

    @Override
    public Level level(long seed) {
        return CastleGenerator.level(this, seed);
    }

    @Override
    public Level area(AreaOrder order, long seed) {
        return CastleGenerator.area(this, order, seed);
    }

    /**
     * This castle with {@code share} of the halls and side rooms, each as big as before.
     */
    public CastleDef scaled(double share) {
        return new CastleDef(id, halls.scaled(share), hallLength, hallWidth, end, sides.scaled(share), sideSize, deeper,
            loops, passage, garrison, fittings, chest);
    }
}
