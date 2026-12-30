package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.route.MobGroup;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.area.AreaPlaces;
import io.github.asdru22.fridium.level.area.Muster;
import io.github.asdru22.fridium.random.Seeds;

import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.Stream;

/**
 * Generates a castle from a {@link CastleDef} and a seed alone: where its rooms are ({@link CastleLayout}), what they
 * are built of ({@link CastlePlan}), what they hold ({@link CastleHoldings}) and what stands about in what room that
 * leaves ({@link CastleFittings}). Heroes appear in the first room, and
 * the door out is in the last. Each step rolls from its own part of the seed. Pure.
 */
public final class CastleGenerator {
    private CastleGenerator() {
    }

    /**
     * The level {@code seed} makes of {@code castle} to play alone: always the same one.
     */
    public static Level level(CastleDef castle, long seed) {
        var layout = CastleLayout.roll(castle, 0, rng(seed, "layout"));
        var plan = new CastlePlan(layout, rng(seed, "plan"));
        var pool = castle.garrison().mobs();
        Muster any = (count, rng) -> Stream.generate(() -> new MobGroup(1, 1, List.of(pool.roll(rng)))).limit(count).toList();
        var held = new CastleHoldings(castle, layout, plan, any, 0, rng(seed, "holdings"));
        var b = tiles(plan, fittings(castle, layout, plan, held, seed));
        b.mark(new Marker(MarkerKind.HERO, plan.start.f(), plan.start.g()));
        b.mark(new Marker(MarkerKind.DOOR, plan.door.at().f(), plan.door.at().g(), Level.PARSED_DOOR, plan.door.turn()));
        AreaPlaces.mark(b, held.mobs);
        AreaPlaces.mark(b, held.chests, castle.chest());
        return b.build();
    }

    /**
     * The big area {@code seed} makes of {@code castle} as {@code order} asks: always the same one. Heroes come in by a
     * door in the first room, and the doors into side rooms are in side rooms of the castle that lead nowhere else.
     *
     * @throws IllegalStateException if its rooms do not fit around each other, or no hall has room for its NPCs
     */
    public static Level area(CastleDef castle, AreaOrder order, long seed) {
        var sized = castle.scaled(order.size().castleShare());
        int sides = order.sides().size();
        var layout = CastleLayout.roll(sized, sides, rng(seed, "layout"));
        var plan = new CastlePlan(layout, rng(seed, "plan"));
        var doors = rng(seed, "doors");
        var entrance = plan.enter(doors);
        var branches = plan.branch(sides, doors);
        var held = new CastleHoldings(sized, layout, plan, (count, rng) -> MobGroups.fill(order.depth(), count, rng),
            order.npcs().size(), rng(seed, "holdings"));
        if (held.npcs.size() < order.npcs().size())
            throw new IllegalStateException("No room beside the way of castle " + castle.id());
        return new AreaPlaces(entrance, plan.door, branches, held.mobs, held.chests,
            held.npcs.stream().map(Tile::spot).toList())
            .build(tiles(plan, fittings(sized, layout, plan, held, seed)), order);
    }

    private static SplittableRandom rng(long seed, String part) {
        return new SplittableRandom(Seeds.of(seed, part));
    }

    private static CastleFittings fittings(CastleDef castle, CastleLayout layout, CastlePlan plan, CastleHoldings held,
                                           long seed) {
        return new CastleFittings(castle.fittings(), layout, plan, held.taken, rng(seed, "fittings"));
    }

    private static Level.Builder tiles(CastlePlan plan, CastleFittings fittings) {
        var b = Level.builder(plan.width, plan.height);
        for (int f = 0; f < plan.width; f++) for (int g = 0; g < plan.height; g++) b.column(f, g, fittings.column(f, g));
        return b;
    }
}
