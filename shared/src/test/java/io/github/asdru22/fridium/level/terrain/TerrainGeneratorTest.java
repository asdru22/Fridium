package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.MobGroups;
import io.github.asdru22.fridium.content.terrain.AreaSize;
import io.github.asdru22.fridium.content.terrain.Hills;
import io.github.asdru22.fridium.content.terrain.Obstacles;
import io.github.asdru22.fridium.content.terrain.Outline;
import io.github.asdru22.fridium.content.terrain.Scatter;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.level.area.DoorSpot;
import io.github.asdru22.fridium.net.Network;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.BiConsumer;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class TerrainGeneratorTest {
    private static final int SEEDS = 12;
    /**
     * Next tiles by the letters of a path's variants: n is +f, e is -g, s is -f, w is +g.
     */
    private static final String EDGES = "nesw";
    private static final int[] DF = {1, 0, -1, 0}, DG = {0, -1, 0, 1};

    /**
     * What trees and rocks are made of.
     */
    private static final Set<BlockDef> GROWN = Set.of(Blocks.TRUNK, Blocks.TRUNK_TOP, Blocks.LEAVES, Blocks.LEAVES_LIGHT,
        Blocks.ROCK);

    /**
     * Levels of every terrain, one per seed: generated once, as every test looks at the same ones.
     */
    private static final Map<TerrainDef, List<Level>> LEVELS = new LinkedHashMap<>();

    @BeforeAll
    static void generate() {
        for (var terrain : openLand())
            LEVELS.put(terrain, LongStream.range(0, SEEDS).parallel()
                .mapToObj(seed -> TerrainGenerator.level(terrain, seed)).toList());
    }

    private static List<TerrainDef> openLand() {
        return Terrains.all().stream().filter(TerrainDef.class::isInstance).map(TerrainDef.class::cast).toList();
    }

    /**
     * Calls {@code check} with each of {@link #LEVELS}.
     */
    private static void everywhere(BiConsumer<TerrainDef, Level> check) {
        LEVELS.forEach((terrain, levels) -> levels.forEach(level -> check.accept(terrain, level)));
    }

    @Test
    void theSeedDecidesTheLevel() {
        var one = LevelFormat.writeCompact(TerrainGenerator.level(Terrains.MEADOW, 1));
        assertEquals(one, LevelFormat.writeCompact(TerrainGenerator.level(Terrains.MEADOW, 1)));
        assertNotEquals(one, LevelFormat.writeCompact(TerrainGenerator.level(Terrains.MEADOW, 2)));
    }

    /**
     * About as wide as asked for on average, never much wider, with pockets that only their necks join to it.
     */
    @Test
    void theLandIsAStripWithPockets() {
        for (var terrain : openLand())
            for (long seed = 0; seed < SEEDS; seed++) {
                int pockets = 2 + (int) seed % 4;
                var plan = StripStep.run(terrain, pockets, seed).plan();
                var tiles = new int[pockets + 1];
                double furthest = 0;
                for (int i = 0; i < plan.size(); i++) {
                    if (!plan.land[i]) continue;
                    tiles[plan.pocket[i]]++;
                    if (plan.pocket[i] == 0) furthest = Math.max(furthest, plan.off[i]);
                }
                double width = tiles[0] / (double) terrain.length();
                assertTrue(width > terrain.width() * 0.8 && width < terrain.width() * 1.1, terrain.id() + " is " + width + " wide");
                assertTrue(furthest <= (terrain.width() + terrain.outline().inset()) / 2.0, "edge " + furthest + " off");
                for (int pocket = 1; pocket <= pockets; pocket++)
                    assertTrue(tiles[pocket] > 70, "pocket of " + tiles[pocket] + " tiles");
            }
    }

    /**
     * The way is the strip: doors into side rooms and chests take a walk off it, and so does about every third camp.
     */
    @Test
    void sideDoorsAndChestsAreInPocketsAndMostCampsOnTheWay() {
        int onWay = 0, inPockets = 0;
        for (var terrain : openLand())
            for (long seed = 0; seed < SEEDS; seed++) {
                int sides = 1 + (int) seed % 3;
                var strip = StripStep.run(terrain, sides + AreaSize.CHESTS, seed);
                var plan = strip.plan();
                var placed = new AreaStep(strip, sides, AreaSize.at(1 + (int) seed).mobs(),
                    (count, rng) -> MobGroups.fill(1, count, rng), new SplittableRandom(seed));
                assertEquals(0, plan.pocket[placed.index(placed.entrance.at())]);
                assertEquals(0, plan.pocket[placed.index(placed.exit.at())]);
                var pockets = new HashSet<Integer>();
                for (var side : placed.sides) pockets.add(plan.pocket[placed.index(side.at())]);
                for (var chest : placed.chests()) pockets.add(plan.pocket[placed.index(chest)]);
                assertFalse(pockets.contains(0), "off the way");
                assertEquals(sides + AreaSize.CHESTS, pockets.size(), "a pocket each");
                for (int camp : placed.camps) if (plan.pocket[camp] == 0) onWay++;
                else inPockets++;
            }
        double share = onWay / (double) (onWay + inPockets);
        assertTrue(share > 0.6 && share < 0.75, share + " of the camps are on the way");
    }

    @Test
    void theStripWindsButGoesOn() {
        for (long seed = 0; seed < SEEDS; seed++) {
            var strip = StripStep.run(Terrains.MEADOW, 4, seed);
            double length = strip.last().along(), apart = Math.hypot(strip.last().f() - strip.first().f(),
                strip.last().g() - strip.first().g());
            assertEquals(Terrains.MEADOW.length() - Terrains.MEADOW.width(), length);
            assertTrue(apart > length * 0.4 && apart < length * 0.95, apart + " apart, " + length + " along");
        }
    }

    @Test
    void theLandIsRingedByBarriersAndItsEdgeIsUneven() {
        everywhere((terrain, level) -> {
            for (int tile : land(level)) {
                int f = tile % level.width(), g = tile / level.width();
                for (int df = -1; df <= 1; df++)
                    for (int dg = -1; dg <= 1; dg++)
                        assertFalse(level.column(f + df, g + dg).isEmpty(), "open edge at " + f + ", " + g);
            }
        });
        var plan = StripStep.run(Terrains.MEADOW, 0, 1).plan();
        // How far off the middle line the edge is, by where along it.
        var edge = new HashMap<Long, Double>();
        for (int i = 0; i < plan.size(); i++) if (plan.land[i]) edge.merge(Math.round(plan.along[i]), plan.off[i], Math::max);
        double nearest = edge.values().stream().mapToDouble(d -> d).min().orElseThrow();
        double furthest = edge.values().stream().mapToDouble(d -> d).max().orElseThrow();
        assertTrue(furthest - nearest > 1.5, "edge from " + nearest + " to " + furthest);
    }

    @Test
    void theLandIsMostlyFlatAndNoStepIsHigherThanABlock() {
        everywhere((terrain, level) -> {
            int flat = 0, half = 0, full = 0;
            var land = land(level);
            for (int tile : land) {
                int f = tile % level.width(), g = tile / level.width();
                float rise = rise(level, f, g);
                assertTrue(rise >= 0 && rise <= terrain.hills().max(), "rise " + rise);
                if (rise == 0) flat++;
                for (int d = 0; d < 2; d++) {
                    if (!isLand(level, f + DF[d], g + DG[d])) continue;
                    float step = Math.abs(rise - rise(level, f + DF[d], g + DG[d]));
                    assertTrue(step <= 1, "step of " + step + " at " + f + ", " + g);
                    if (step == 0.5f) half++;
                    if (step == 1) full++;
                }
            }
            assertTrue(flat >= land.size() * terrain.hills().flat() * 0.98, terrain.id() + " flat " + flat);
            assertTrue(half > 0 && full > 0, terrain.id() + " has " + half + " half steps and " + full + " full ones");
        });
    }

    @Test
    void everyOpenTileIsReachedFromWhereHeroesAppear() {
        everywhere(TerrainGeneratorTest::allReached);
    }

    private static void allReached(TerrainDef terrain, Level level) {
        var hero = level.markers(MarkerKind.HERO).getFirst();
        var reached = new HashSet<Integer>();
        var next = new ArrayDeque<>(List.of(hero.g() * level.width() + hero.f()));
        while (!next.isEmpty()) {
            int tile = next.poll(), f = tile % level.width(), g = tile / level.width();
            if (inTheWay(level, f, g) || !reached.add(tile)) continue;
            for (int d = 0; d < 4; d++) next.add((g + DG[d]) * level.width() + f + DF[d]);
        }
        for (int tile : land(level))
            assertTrue(reached.contains(tile) || inTheWay(level, tile % level.width(), tile / level.width()),
                terrain.id() + " cuts off " + tile);
    }

    /**
     * Played alone it is as a full-size area, but for doors: only the one out, across the land from where heroes appear.
     */
    @Test
    void everythingIsThere() {
        everywhere((terrain, level) -> {
            assertEquals(1, level.markers(MarkerKind.HERO).size());
            assertEquals(AreaSize.CHESTS, level.props(Props.CHEST).size(), terrain.id());
            assertEquals(List.of(Level.PARSED_DOOR), level.props(Props.DOOR).stream().map(PlacedProp::ref).toList());
            var size = AreaSize.at(AreaSize.FULL_FROM).mobs();
            int mobs = level.markers(MarkerKind.MOB).size();
            assertTrue(mobs >= size.min() && mobs <= size.max(), "mobs " + mobs);
            var spots = new HashSet<Integer>();
            for (var placed : level.placed()) {
                assertFalse(inTheWay(level, placed.f(), placed.g()), placed.toString());
                assertTrue(spots.add(placed.g() * level.width() + placed.f()), "two things at " + placed);
            }
            int walls = tiles(level, (f, g) -> level.column(f, g).equals(DoorSpot.WALL));
            assertEquals(3, walls, "only the door out leans on a wall");
        });
    }

    /**
     * Camps are fought one at a time: a mob of one gives up before it is led to another.
     */
    @Test
    void mobsAreInTheirCampOrPastTheChaseRange() {
        everywhere((terrain, level) -> {
            var mobs = level.markers(MarkerKind.MOB);
            for (var a : mobs)
                for (var b : mobs) {
                    double apart = distance(a, b);
                    assertTrue(apart < 3 || apart > 9, a + " and " + b + " are " + apart + " apart");
                }
        });
    }

    @Test
    void pathsJoinUpAndLeadToEverySiteOnFlatGround() {
        everywhere((terrain, level) -> {
            var hero = level.markers(MarkerKind.HERO).getFirst();
            var walked = new HashSet<Integer>();
            var next = new ArrayDeque<>(List.of(hero.g() * level.width() + hero.f()));
            while (!next.isEmpty()) {
                int tile = next.poll(), f = tile % level.width(), g = tile / level.width();
                if (!walked.add(tile)) continue;
                assertEquals(0, rise(level, f, g), "path climbs at " + f + ", " + g);
                assertFalse(level.column(f, g).getLast().block().flat(), "path overgrown at " + f + ", " + g);
                for (int d = 0; d < 4; d++) {
                    if (!leaves(level, f, g, d)) continue;
                    assertTrue(leaves(level, f + DF[d], g + DG[d], (d + 2) % 4), "path breaks off at " + f + ", " + g);
                    next.add((g + DG[d]) * level.width() + f + DF[d]);
                }
            }
            int tiles = 0;
            for (int tile : land(level)) if (path(level, tile % level.width(), tile / level.width()) != null) tiles++;
            assertEquals(tiles, walked.size(), "some path is apart from the rest");
            for (var chest : level.props(Props.CHEST))
                assertTrue(walked.contains(chest.g() * level.width() + chest.f()), "no path to " + chest);
            for (var mob : level.markers(MarkerKind.MOB)) {
                boolean near = false;
                for (int df = -2; df <= 2; df++)
                    for (int dg = -2; dg <= 2; dg++)
                        near |= walked.contains((mob.g() + dg) * level.width() + mob.f() + df);
                assertTrue(near, "no path to " + mob);
            }
        });
    }

    /**
     * Over all levels of a terrain: one alone has too few rocks to tell.
     */
    @Test
    void obstaclesAndDecorationsCoverAboutWhatWasAskedFor() {
        LEVELS.forEach((terrain, levels) -> {
            for (var scatter : terrain.obstacles())
                assertCovers(terrain, scatter, levels,
                    (level, f, g) -> level.column(f, g).contains(scatter.kind().grow(new SplittableRandom(1)).getFirst()));
            for (var scatter : terrain.decos())
                assertCovers(terrain, scatter, levels, (level, f, g) -> level.column(f, g).contains(scatter.kind().state()));
        });
    }

    /**
     * One or two blocks of trunk under one or two of leaves, all of which there are.
     */
    @Test
    void treesAreTwoToFourBlocksTallAndDiffer() {
        var trees = new HashSet<List<BlockDef>>();
        everywhere((terrain, level) -> tiles(level, (f, g) -> {
            var stack = level.column(f, g);
            int foot = stack.indexOf(Blocks.TRUNK.state());
            if (foot >= 0) trees.add(stack.stream().skip(foot).map(BlockState::block).toList());
            return foot >= 0;
        }));
        for (var tree : trees) {
            int trunk = tree.contains(Blocks.TRUNK_TOP) ? 2 : 1;
            if (trunk == 2) assertSame(Blocks.TRUNK_TOP, tree.get(1));
            var leaves = tree.subList(trunk, tree.size());
            assertTrue(!leaves.isEmpty() && leaves.size() <= 2, tree.toString());
            assertTrue(Set.of(Blocks.LEAVES, Blocks.LEAVES_LIGHT).containsAll(leaves), tree.toString());
        }
        // Two kinds of trunk, with two looks of one leaf block or four of two.
        assertEquals(2 * (2 + 4), trees.size());
    }

    private static void assertCovers(TerrainDef terrain, Scatter<?> scatter, List<Level> levels, Grown grown) {
        double land = levels.stream().mapToInt(level -> land(level).size()).sum();
        double cover = levels.stream().mapToInt(level -> tiles(level, (f, g) -> grown.is(level, f, g))).sum() / land;
        assertTrue(cover > scatter.cover() * 0.6 && cover < scatter.cover() * 1.3,
            terrain.id() + " " + scatter + " covers " + cover);
    }

    private interface Grown {
        boolean is(Level level, int f, int g);
    }

    /**
     * Obstacles thick enough to wall land in are thinned until all of it is reached; also on narrow, flat land with a
     * smooth edge.
     */
    @Test
    void extremeTerrainStillWorks() {
        var tiny = TerrainDef.builder("tiny").size(10, 90).outline(new Outline(0, 5)).hills(new Hills(5, 1, 0, 0))
            .obstacle(Scatter.even(Obstacles.TREE, 0.6)).build();
        for (long seed = 0; seed < SEEDS; seed++) {
            var level = TerrainGenerator.level(tiny, seed);
            allReached(tiny, level);
            assertFalse(level.markers(MarkerKind.MOB).isEmpty());
        }
        assertThrows(IllegalArgumentException.class, () -> TerrainDef.builder("square").size(50, 50).build());
    }

    @Test
    void aBigLevelFitsInOneMessage() {
        var big = TerrainDef.builder("big").size(40, 300).obstacle(new Scatter<>(Obstacles.TREE, 0.1, 0.25, 14))
            .deco(new Scatter<>(Blocks.TALL_GRASS, 0.12, 0.4, 12)).build();
        int size = LevelFormat.writeCompact(TerrainGenerator.level(big, 1)).length();
        assertTrue(size < Network.OBJECT_BUFFER / 2, "level of " + size);
    }

    private interface Tile {
        boolean is(int f, int g);
    }

    private static int tiles(Level level, Tile tile) {
        int count = 0;
        for (int f = 0; f < level.width(); f++) for (int g = 0; g < level.height(); g++) if (tile.is(f, g)) count++;
        return count;
    }

    private static double distance(Marker a, Marker b) {
        return Math.hypot(a.f() - b.f(), a.g() - b.g());
    }

    private static boolean isLand(Level level, int f, int g) {
        var stack = level.column(f, g);
        return !stack.isEmpty() && stack.getFirst().block() != Blocks.BARRIER && !stack.equals(DoorSpot.WALL);
    }

    /**
     * Whether nobody stands on tile (f, g), or something grows there. One gets around a tree and over a rock, but the
     * land hangs together without that.
     */
    private static boolean inTheWay(Level level, int f, int g) {
        return level.closed(f, g) || level.column(f, g).stream().map(BlockState::block).anyMatch(GROWN::contains);
    }

    private static Set<Integer> land(Level level) {
        var land = new HashSet<Integer>();
        for (int f = 0; f < level.width(); f++)
            for (int g = 0; g < level.height(); g++) if (isLand(level, f, g)) land.add(g * level.width() + f);
        return land;
    }

    /**
     * Blocks the ground at (f, g) rises above the floor, without what grows there.
     */
    private static float rise(Level level, int f, int g) {
        float top = 0;
        for (var block : level.column(f, g)) if (!GROWN.contains(block.block())) top += block.block().height();
        return top - Level.FLOOR_H;
    }

    /**
     * The letters of the edges the path on (f, g) leaves by, or null for no path.
     */
    private static String path(Level level, int f, int g) {
        for (var block : level.column(f, g))
            if (block.block() == Blocks.GRASS_PATH) return block.id().replaceAll(".*\\[|]", "");
        return null;
    }

    private static boolean leaves(Level level, int f, int g, int d) {
        var path = path(level, f, g);
        return path != null && path.indexOf(EDGES.charAt(d)) >= 0;
    }
}
