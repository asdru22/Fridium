package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.terrain.Sites;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.area.AreaOrder;
import io.github.asdru22.fridium.level.area.AreaPlaces;
import io.github.asdru22.fridium.level.area.BigArea;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Generates open land from a {@link TerrainDef} and a seed alone: gentle hills shaped by noise, an uneven edge walled
 * off by invisible barriers, camps of mobs and chests with paths to them from where heroes appear, and obstacles and
 * decorations in patches. Heroes can get to every tile without an obstacle on it. Each step rolls from its own part of
 * the seed, so changing what one does leaves alone those that do not build on it. Pure.
 */
public final class TerrainGenerator {
    private TerrainGenerator() {
    }

    /**
     * The level {@code seed} makes of {@code terrain}: always the same one.
     */
    public static Level level(TerrainDef terrain, long seed) {
        var plan = land(terrain, seed);
        var placed = SitesStep.run(plan, terrain.sites(), new SplittableRandom(Seeds.of(seed, "sites")));
        PathsStep.from(plan, placed.start(), terrain.pathWander(), Seeds.of(seed, "paths")).reach(placed.sites());
        var b = grown(plan, terrain, placed.start(), seed);
        mark(b, plan, placed, terrain.sites(), new SplittableRandom(Seeds.of(seed, "camps")));
        return b.build();
    }

    /**
     * The big area {@code seed} makes of {@code terrain} as {@code order} asks: always the same one. Its doors lean on
     * pieces of wall on the land, and a path leads from the entrance to the exit, off which the others fork.
     *
     * @throws IllegalStateException if not everything ordered finds a place
     */
    public static BigArea area(TerrainDef terrain, AreaOrder order, long seed) {
        var sized = terrain.scaled(order.size().landShare());
        var plan = land(sized, seed);
        var placed = new AreaStep(plan, order, new SplittableRandom(Seeds.of(seed, "area")));
        int start = placed.index(placed.entrance.at());
        var paths = PathsStep.from(plan, start, sized.pathWander(), Seeds.of(seed, "paths"));
        paths.reach(List.of(placed.index(placed.exit.at())));
        var way = new boolean[plan.size()];
        for (int i = 0; i < way.length; i++) way[i] = plan.path[i] != 0;
        paths.reach(placed.sites());
        var npc = placed.npc(way);
        return new AreaPlaces(placed.entrance, placed.exit, placed.sides, placed.mobs, placed.chests(), npc)
            .build(grown(plan, sized, start, seed), order);
    }

    /**
     * The bare land of {@code terrain}, with its hills.
     */
    private static TerrainPlan land(TerrainDef terrain, long seed) {
        var plan = new TerrainPlan(terrain.width(), terrain.height());
        OutlineStep.run(plan, terrain.outline(), Seeds.of(seed, "outline"));
        HillsStep.raise(plan, terrain.hills(), Seeds.of(seed, "hills"));
        return plan;
    }

    /**
     * The tiles of {@code plan}, whose paths are laid, once what grows on {@code terrain} has: every open one is
     * reached from {@code start}.
     */
    private static Level.Builder grown(TerrainPlan plan, TerrainDef terrain, int start, long seed) {
        HillsStep.settle(plan);
        ScatterStep.obstacles(plan, terrain, start, Seeds.of(seed, "obstacles"));
        ScatterStep.decos(plan, terrain, Seeds.of(seed, "decos"));
        var b = Level.builder(plan.width, plan.height);
        for (int i = 0; i < plan.size(); i++) {
            b.column(plan.f(i), plan.g(i), column(plan, i));
            b.deco(plan.f(i), plan.g(i), plan.decos[i]);
        }
        return b;
    }

    /**
     * The blocks of {@code tile}: ground and what stands on it, or off the land a barrier beside it and nothing
     * further out.
     */
    private static List<BlockDef> column(TerrainPlan plan, int tile) {
        if (!plan.land[tile]) return besideLand(plan, tile) ? List.of(Blocks.BARRIER) : List.of();
        if (plan.wall[tile]) return List.of(Blocks.CASTLE_WALL, Blocks.CASTLE_WALL);
        if (plan.path[tile] != 0) return List.of(PathBlocks.of(plan.path[tile]));
        var stack = new ArrayList<BlockDef>();
        float rise = plan.rise[tile];
        for (int h = 0; h < Math.ceil(rise); h++) stack.add(Blocks.DIRT);
        stack.add(rise == Math.rint(rise) ? Blocks.GRASS : Blocks.HALF_GRASS);
        if (plan.obstacles[tile] != null) stack.addAll(plan.obstacles[tile].blocks());
        return stack;
    }

    private static boolean besideLand(TerrainPlan plan, int tile) {
        for (int df = -1; df <= 1; df++)
            for (int dg = -1; dg <= 1; dg++) if (plan.isLand(plan.f(tile) + df, plan.g(tile) + dg)) return true;
        return false;
    }

    private static void mark(Level.Builder b, TerrainPlan plan, SitesStep.Placed placed, Sites sites,
                             SplittableRandom rng) {
        b.mark(new Marker(MarkerKind.HERO, plan.f(placed.start()), plan.g(placed.start())));
        if (!placed.camps().isEmpty()) b.pool(sites.mobs());
        for (int camp : placed.camps()) {
            int mobs = rng.nextInt(sites.minMobs(), sites.maxMobs() + 1);
            // Each of the camp's 3 by 3 tiles is as likely to get one of the mobs left.
            for (int spot = 0; spot < Sites.CAMP_ROOM; spot++) {
                if (rng.nextInt(Sites.CAMP_ROOM - spot) >= mobs) continue;
                mobs--;
                b.mark(new Marker(MarkerKind.MOB, plan.f(camp) + spot % 3 - 1, plan.g(camp) + spot / 3 - 1,
                    sites.mobs().name()));
            }
        }
        for (int chest : placed.chests())
            b.mark(new Marker(MarkerKind.CHEST, plan.f(chest), plan.g(chest), LootTables.id(sites.chest())));
    }
}
