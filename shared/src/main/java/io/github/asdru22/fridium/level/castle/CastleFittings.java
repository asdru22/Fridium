package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.terrain.Fittings;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * What stands on the floor of a castle beside its {@link CastleHoldings}, which had their pick of the tiles: vases along
 * the walls of halls and side rooms, and patches of spikes in some side rooms. None is on the carpet, nor right at a way
 * in or a door. Whatever they leave of a room stays in one piece, so all of it is reached without stepping on spikes or
 * climbing a vase.
 */
final class CastleFittings {
    /**
     * Patches of spikes tried in a room before it goes without.
     */
    private static final int TRIES = 20;

    private final CastleLayout layout;
    private final CastlePlan plan;
    private final Set<Tile> taken;
    private final SplittableRandom rng;
    private final Map<Tile, BlockDef> blocks = new HashMap<>();

    /**
     * @param taken tiles that hold something else
     */
    CastleFittings(Fittings fittings, CastleLayout layout, CastlePlan plan, Set<Tile> taken, SplittableRandom rng) {
        this.layout = layout;
        this.plan = plan;
        this.taken = taken;
        this.rng = rng;
        for (int i = layout.start() + 1; i < layout.end(); i++) vases(i, fittings.hallVases().roll(rng));
        for (int i = layout.way(); i < layout.rooms.size(); i++) {
            vases(i, fittings.sideVases().roll(rng));
            if (rng.nextDouble() < fittings.spiked()) spikes(i, fittings.spikes().roll(rng));
        }
    }

    /**
     * The blocks of tile (f, g), bottom first, with what stands there.
     */
    List<BlockState> column(int f, int g) {
        var floor = plan.column(f, g);
        var on = blocks.get(new Tile(f, g));
        if (on == null) return floor;
        var column = new ArrayList<>(floor);
        column.add(on.state());
        return column;
    }

    private void vases(int room, int count) {
        var inside = layout.rooms.get(room).area().grown(-1);
        var spots = free(room);
        spots.removeIf(inside::contains);
        while (count > 0 && !spots.isEmpty())
            if (put(room, Blocks.VASE, List.of(spots.remove(rng.nextInt(spots.size()))))) count--;
    }

    private void spikes(int room, int size) {
        var free = free(room);
        if (size == 0 || free.isEmpty()) return;
        for (int i = 0; i < TRIES; i++) {
            var patch = patch(free, size);
            if (patch.size() == size && put(room, Blocks.SPIKES, patch)) return;
        }
    }

    /**
     * {@code size} of the {@code free} tiles that touch, or fewer if no more do around the one it starts from.
     */
    private Set<Tile> patch(List<Tile> free, int size) {
        var patch = new HashSet<Tile>();
        var next = new ArrayList<>(List.of(free.get(rng.nextInt(free.size()))));
        while (patch.size() < size && !next.isEmpty()) {
            var tile = next.remove(rng.nextInt(next.size()));
            if (!patch.add(tile)) continue;
            for (var heading : Heading.values()) {
                var beside = tile.step(heading, 1);
                if (free.contains(beside) && !patch.contains(beside)) next.add(beside);
            }
        }
        return patch;
    }

    /**
     * The tiles of room {@code room} something may still be put on.
     */
    private List<Tile> free(int room) {
        var ways = plan.ways(room).stream().map(way -> new Area(way.f(), way.g(), way.f(), way.g()).grown(1)).toList();
        var free = layout.rooms.get(room).area().tiles();
        free.removeIf(t -> !open(t) || plan.carpet(t) || taken.contains(t) || ways.stream().anyMatch(way -> way.contains(t)));
        return free;
    }

    private boolean open(Tile tile) {
        return plan.open(tile) && !blocks.containsKey(tile);
    }

    /**
     * Puts {@code block} on each of {@code tiles} of room {@code room}, unless that would cut a part of the room off.
     */
    private boolean put(int room, BlockDef block, Collection<Tile> tiles) {
        for (var tile : tiles) blocks.put(tile, block);
        if (whole(room)) return true;
        for (var tile : tiles) blocks.remove(tile);
        return false;
    }

    /**
     * Whether one gets from a way into room {@code room} to all of it that is open, never leaving it.
     */
    private boolean whole(int room) {
        var open = new HashSet<>(layout.rooms.get(room).area().tiles());
        open.removeIf(t -> !open(t));
        var next = new ArrayDeque<Tile>();
        var from = plan.ways(room).getFirst();
        open.remove(from);
        next.add(from);
        while (!next.isEmpty()) {
            var tile = next.poll();
            for (var heading : Heading.values()) {
                var beside = tile.step(heading, 1);
                if (open.remove(beside)) next.add(beside);
            }
        }
        return open.isEmpty();
    }
}
