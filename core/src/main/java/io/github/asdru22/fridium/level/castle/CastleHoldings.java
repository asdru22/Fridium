package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.Garrison;
import io.github.asdru22.fridium.content.terrain.Span;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;

/**
 * Where a castle's chests and mobs are. A chest is in the last room and in each side room that leads nowhere else, as
 * far from the ways in as it gets. Every room but the first has a camp of mobs, unless one is too near already: the
 * last room picks first, then the halls, then the side rooms.
 */
final class CastleHoldings {
    final List<Tile> chests = new ArrayList<>();
    final List<Tile> mobs = new ArrayList<>();
    private final CastleLayout layout;
    private final CastlePlan plan;
    private final Garrison garrison;
    private final SplittableRandom rng;
    /**
     * The middle of every camp, and where heroes appear.
     */
    private final List<Tile> camps = new ArrayList<>();
    /**
     * Tiles that hold something already.
     */
    private final Set<Tile> taken = new HashSet<>();

    CastleHoldings(CastleDef castle, CastleLayout layout, CastlePlan plan, SplittableRandom rng) {
        this.layout = layout;
        this.plan = plan;
        this.garrison = castle.garrison();
        this.rng = rng;
        camps.add(plan.start);
        taken.add(plan.door);

        chest(layout.end());
        for (int i = layout.way(); i < layout.rooms.size(); i++) if (layout.passagesOf(i).size() == 1) chest(i);

        camp(layout.end(), garrison.end());
        for (int i = layout.start() + 1; i < layout.end(); i++) camp(i, garrison.hall());
        for (int i = layout.way(); i < layout.rooms.size(); i++) camp(i, garrison.side());
    }

    private void chest(int room) {
        var ways = plan.ways(room);
        tiles(layout.rooms.get(room).area().grown(-1)).stream()
            .filter(t -> plan.open(t) && !plan.carpet(t))
            .max(Comparator.comparingDouble(t -> ways.stream().mapToDouble(t::distance).min().orElse(0)))
            .ifPresent(t -> {
                chests.add(t);
                taken.add(t);
            });
    }

    private void camp(int room, Span size) {
        int count = size.roll(rng);
        var middles = tiles(layout.rooms.get(room).area().grown(-1));
        middles.removeIf(t -> camps.stream().anyMatch(c -> c.distance(t) < garrison.spacing()) || spots(t).size() < count);
        if (count == 0 || middles.isEmpty()) return;
        var middle = middles.get(rng.nextInt(middles.size()));
        camps.add(middle);
        var spots = spots(middle);
        Collections.shuffle(spots, Random.from(rng));
        mobs.addAll(spots.subList(0, count));
        taken.addAll(spots.subList(0, count));
    }

    /**
     * The free ones of the 3 by 3 tiles around {@code middle}.
     */
    private List<Tile> spots(Tile middle) {
        var spots = tiles(new Area(middle.f() - 1, middle.g() - 1, middle.f() + 1, middle.g() + 1));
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
