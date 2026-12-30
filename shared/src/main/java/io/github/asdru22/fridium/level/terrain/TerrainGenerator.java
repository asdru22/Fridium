package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.blocks.Edges;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.terrain.AreaSize;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.area.AreaPlaces;
import io.github.asdru22.fridium.level.area.DoorSpot;
import io.github.asdru22.fridium.level.area.Spot;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Generates open land from a {@link TerrainDef} and a seed alone: a long, winding strip with pockets off it, its uneven
 * edge walled off by invisible barriers, gentle hills shaped by noise, camps of mobs and chests with paths to them from
 * where heroes appear at one end, a door out at the other, and obstacles and decorations in patches. Heroes can get to every tile without an obstacle on it, going around every one. Each step rolls from its own part of
 * the seed, so changing what one does leaves alone those that do not build on it. Pure.
 */
public final class TerrainGenerator {
    private TerrainGenerator() {
    }

    /**
     * The level {@code seed} makes of {@code terrain} to play alone: always the same one. A full-size area with the
     * mobs of the first depth and no doors but the one out.
     *
     * @throws IllegalStateException if not everything finds a place
     */
    public static Level level(TerrainDef terrain, long seed) {
        var laid = lay(terrain, 0, 0, AreaSize.at(AreaSize.FULL_FROM), 1, seed);
        var placed = laid.placed;
        // Heroes appear in place of a door in, which needs no wall.
        var start = placed.entrance.at();
        for (var behind : placed.entrance.wall()) laid.plan.wall[placed.index(behind)] = false;
        var b = grown(laid.plan, terrain, placed.index(start), seed);
        b.mark(new Marker(MarkerKind.HERO, start.f(), start.g()));
        b.mark(placed.exit.marker(Level.PARSED_DOOR));
        AreaPlaces.mark(b, placed.mobs);
        AreaPlaces.mark(b, placed.chests(), LootTables.CHEST);
        return b.build();
    }

    /**
     * The big area {@code seed} makes of {@code terrain} as {@code order} asks: always the same one. Its doors lean on
     * pieces of wall on the land, and a path leads from the entrance to the exit, off which the others fork.
     *
     * @throws IllegalStateException if not everything ordered finds a place
     */
    public static Level area(TerrainDef terrain, AreaOrder order, long seed) {
        var sized = terrain.scaled(order.size().landShare());
        var laid = lay(sized, order.sides().size(), order.npcs().size(), order.size(), order.depth(), seed);
        var placed = laid.placed;
        return new AreaPlaces(placed.entrance, placed.exit, placed.sides, placed.mobs, placed.chests(), laid.npcs)
            .build(grown(laid.plan, sized, placed.index(placed.entrance.at()), seed), order);
    }

    /**
     * The land of {@code terrain} with its hills, where everything on it is, and the paths there: first the way, from
     * the entrance to the exit, then the others off it.
     *
     * @param sides doors into side rooms
     * @param size  how many mobs there are
     * @param depth which mobs there are
     */
    private static Laid lay(TerrainDef terrain, int sides, int npcs, AreaSize size, int depth, long seed) {
        // A pocket for each side door and each chest.
        var strip = StripStep.run(terrain, sides + AreaSize.CHESTS, Seeds.of(seed, "strip"));
        var plan = strip.plan();
        HillsStep.raise(plan, terrain.hills(), Seeds.of(seed, "hills"));
        var placed = new AreaStep(strip, sides, size.mobs(), (count, rng) -> MobGroups.fill(depth, count, rng),
            new SplittableRandom(Seeds.of(seed, "area")));
        var paths = PathsStep.from(plan, placed.index(placed.entrance.at()), terrain.pathWander(), Seeds.of(seed, "paths"));
        paths.reach(List.of(placed.index(placed.exit.at())));
        var way = new boolean[plan.size()];
        for (int i = 0; i < way.length; i++) way[i] = plan.path[i] != 0;
        paths.reach(placed.sites());
        return new Laid(plan, placed, placed.npcs(way, npcs));
    }

    private record Laid(TerrainPlan plan, AreaStep placed, List<Spot> npcs) {
    }

    /**
     * The tiles of {@code plan}, whose paths are laid, once what grows on {@code terrain} has: every open one is
     * reached from {@code start}.
     */
    private static Level.Builder grown(TerrainPlan plan, TerrainDef terrain, int start, long seed) {
        HillsStep.settle(plan);
        ScatterStep.obstacles(plan, terrain, start, Seeds.of(seed, "obstacles"));
        ScatterStep.decos(plan, terrain, Seeds.of(seed, "decos"));
        var stacks = new SplittableRandom(Seeds.of(seed, "stacks"));
        var b = Level.builder(plan.width, plan.height);
        for (int i = 0; i < plan.size(); i++) {
            b.column(plan.f(i), plan.g(i), column(plan, i, stacks));
            b.deco(plan.f(i), plan.g(i), plan.decos[i]);
        }
        return b;
    }

    /**
     * The blocks of {@code tile}: ground and what stands on it, or off the land a barrier beside it and nothing
     * further out.
     */
    private static List<BlockState> column(TerrainPlan plan, int tile, SplittableRandom rng) {
        if (!plan.land[tile]) return besideLand(plan, tile) ? Blocks.stack(Blocks.BARRIER) : List.of();
        if (plan.wall[tile]) return DoorSpot.WALL;
        if (plan.path[tile] != 0) return List.of(Blocks.GRASS_PATH.state(Edges.name(plan.path[tile])));
        var stack = new ArrayList<BlockState>();
        float rise = plan.rise[tile];
        for (int h = 0; h < Math.ceil(rise); h++) stack.add(Blocks.DIRT.state());
        stack.add(rise == Math.rint(rise) ? Blocks.GRASS.state() : Blocks.HALF_GRASS.state());
        if (plan.obstacles[tile] != null) stack.addAll(plan.obstacles[tile].grow(rng));
        return stack;
    }

    private static boolean besideLand(TerrainPlan plan, int tile) {
        for (int df = -1; df <= 1; df++)
            for (int dg = -1; dg <= 1; dg++) if (plan.isLand(plan.f(tile) + df, plan.g(tile) + dg)) return true;
        return false;
    }
}
