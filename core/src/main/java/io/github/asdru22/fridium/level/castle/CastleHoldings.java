package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.terrain.AreaSize;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.Garrison;
import io.github.asdru22.fridium.content.terrain.Span;
import io.github.asdru22.fridium.level.area.Camp;
import io.github.asdru22.fridium.level.area.Muster;
import io.github.asdru22.fridium.level.area.Spot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Predicate;

/**
 * Where a castle's chests and mobs are. One chest is in the last room and the others in side rooms that lead nowhere
 * else, {@link AreaSize#CHESTS} in all if there are as many such rooms, each as far from the ways in as it gets. Every room but the first has a camp of mobs, unless one is too near already: the
 * last room picks first, whose camp guards the door out, then the halls, then the side rooms. NPCs
 * stand in a hall beside the way.
 */
final class CastleHoldings {
    /**
     * Tiles from the door out to the middle of its guards' camp, at least and at most.
     */
    private static final double GUARD_MIN = 3.5, GUARD_MAX = 6;
    /**
     * Tiles from an NPC to the carpet, at most, and to the middle of a camp and to another NPC, at least.
     */
    private static final double NPC_ASIDE = 2, NPC_APART = 6, NPCS_APART = 4;
    final List<Spot> chests = new ArrayList<>();
    final List<Camp.Mob> mobs = new ArrayList<>();
    /**
     * Free tiles beside the way, one per NPC asked for, or fewer if the halls have no room.
     */
    final List<Tile> npcs;
    private final CastleLayout layout;
    private final CastlePlan plan;
    private final Garrison garrison;
    private final Muster muster;
    private final SplittableRandom rng;
    /**
     * What camps keep their distance from: the middle of every camp, and where heroes appear.
     */
    private final List<Tile> camps = new ArrayList<>();
    /**
     * Tiles that hold something already.
     */
    private final Set<Tile> taken = new HashSet<>();

    CastleHoldings(CastleDef castle, CastleLayout layout, CastlePlan plan, Muster muster, int npcs,
                   SplittableRandom rng) {
        this.layout = layout;
        this.plan = plan;
        this.garrison = castle.garrison();
        this.muster = muster;
        this.rng = rng;
        camps.add(plan.start);
        plan.doorOf(layout.start()).ifPresent(entrance -> camps.add(Tile.of(entrance.at())));
        for (int i = 0; i < layout.rooms.size(); i++) taken.addAll(plan.ways(i));
        chest(layout.end());
        var deadEnds = new ArrayList<>(layout.deadEnds());
        Collections.shuffle(deadEnds, Random.from(rng));
        deadEnds.stream().limit(AreaSize.CHESTS - 1).forEach(this::chest);
        var door = Tile.of(plan.door.at());
        camp(layout.end(), garrison.end(), t -> t.distance(door) >= GUARD_MIN && t.distance(door) <= GUARD_MAX);
        // Every other camp is further from the door than its guards.
        camps.add(door);
        this.npcs = beside(npcs);
        for (int i = layout.start() + 1; i < layout.end(); i++) camp(i, garrison.hall(), this::clearOfNpc);
        for (int i = layout.way(); i < layout.rooms.size(); i++) camp(i, garrison.side(), this::clearOfNpc);
    }

    private boolean clearOfNpc(Tile tile) {
        return npcs.stream().allMatch(npc -> tile.distance(npc) >= NPC_APART);
    }

    private void chest(int room) {
        var ways = plan.ways(room);
        tiles(layout.rooms.get(room).area().grown(-1)).stream()
            .filter(t -> plan.open(t) && !plan.carpet(t) && !taken.contains(t))
            .max(Comparator.comparingDouble(t -> ways.stream().mapToDouble(t::distance).min().orElse(0)))
            .ifPresent(t -> {
                chests.add(t.spot());
                taken.add(t);
            });
    }

    /**
     * Picks {@code count} tiles of halls beside the carpet, off the ways in, out of the guards' sight: after the first,
     * the nearest that is far enough from the others, so they leave the camps as much room as they can.
     */
    private List<Tile> beside(int count) {
        var spots = new ArrayList<Tile>();
        for (int i = layout.start() + 1; i < layout.end(); i++) {
            var ways = plan.ways(i);
            for (var t : tiles(layout.rooms.get(i).area().grown(-1)))
                if (plan.open(t) && !plan.carpet(t) && ways.stream().allMatch(way -> way.distance(t) > 2)
                    && camps.stream().allMatch(c -> c.distance(t) >= NPC_APART)
                    && tiles(new Area(t.f(), t.g(), t.f(), t.g()).grown((int) NPC_ASIDE)).stream().anyMatch(plan::carpet))
                    spots.add(t);
        }
        var picked = new ArrayList<Tile>();
        if (count > 0 && !spots.isEmpty()) picked.add(spots.get(rng.nextInt(spots.size())));
        while (!picked.isEmpty() && picked.size() < count) {
            var next = spots.stream().filter(t -> picked.stream().allMatch(npc -> npc.distance(t) >= NPCS_APART))
                .min(Comparator.comparingDouble(t -> t.distance(picked.getFirst())));
            if (next.isEmpty()) break;
            picked.add(next.get());
        }
        return picked;
    }

    /**
     * Puts a camp in room {@code room}, its middle on a tile that {@code fit}s, if there is one.
     */
    private void camp(int room, Span size, Predicate<Tile> fit) {
        int count = size.roll(rng);
        var middles = tiles(layout.rooms.get(room).area().grown(-1));
        middles.removeIf(t -> !fit.test(t) || camps.stream().anyMatch(c -> c.distance(t) < garrison.spacing())
            || spots(t).size() < count);
        if (count == 0 || middles.isEmpty()) return;
        var middle = middles.get(rng.nextInt(middles.size()));
        camps.add(middle);
        var camp = Camp.set(muster.groups(count, rng), spots(middle).stream().map(Tile::spot).toList(), rng);
        mobs.addAll(camp);
        for (var mob : camp) taken.add(Tile.of(mob.at()));
    }

    /**
     * The free ones of the 3 by 3 tiles around {@code middle}.
     */
    private List<Tile> spots(Tile middle) {
        var spots = tiles(new Area(middle.f(), middle.g(), middle.f(), middle.g()).grown(1));
        spots.removeIf(t -> !plan.open(t) || taken.contains(t));
        return spots;
    }

    private static List<Tile> tiles(Area area) {
        var tiles = new ArrayList<Tile>();
        for (int f = area.f0(); f <= area.f1(); f++)
            for (int g = area.g0(); g <= area.g1(); g++) tiles.add(new Tile(f, g));
        return tiles;
    }
}
