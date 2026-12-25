package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.decos.Decos;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.terrain.Hills;
import io.github.asdru22.fridium.content.terrain.Obstacles;
import io.github.asdru22.fridium.content.terrain.Outline;
import io.github.asdru22.fridium.content.terrain.Scatter;
import io.github.asdru22.fridium.content.terrain.Sites;
import io.github.asdru22.fridium.content.terrain.TerrainDef;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.level.LevelFormat;
import io.github.asdru22.fridium.level.Marker;
import io.github.asdru22.fridium.level.MarkerKind;
import io.github.asdru22.fridium.level.SpawnPool;
import io.github.asdru22.fridium.net.Network;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class TerrainGeneratorTest {
    private static final int SEEDS = 12;
    /**
     * Next tiles by the letters of path blocks: n is +f, e is -g, s is -f, w is +g.
     */
    private static final String EDGES = "nesw";
    private static final int[] DF = {1, 0, -1, 0}, DG = {0, -1, 0, 1};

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

    @Test
    void theLevelHasTheBoundsAskedForAndIsMostlyLand() {
        everywhere((terrain, level) -> {
            assertEquals(terrain.width(), level.width());
            assertEquals(terrain.height(), level.height());
            assertTrue(land(level).size() > terrain.width() * terrain.height() * 0.6, terrain.id());
        });
    }

    @Test
    void theLandIsRingedByBarriersAndItsEdgeIsUneven() {
        everywhere((terrain, level) -> {
            var insets = new HashSet<Integer>();
            for (int tile : land(level)) {
                int f = tile % level.width(), g = tile / level.width();
                for (int df = -1; df <= 1; df++)
                    for (int dg = -1; dg <= 1; dg++)
                        assertFalse(level.column(f + df, g + dg).isEmpty(), "open edge at " + f + ", " + g);
            }
            for (int f = level.width() / 3; f < level.width() * 2 / 3; f++) {
                int g = 0;
                while (!isLand(level, f, g)) g++;
                insets.add(g);
            }
            assertTrue(insets.size() > 2, terrain.id() + " edge " + insets);
        });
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
        everywhere((terrain, level) -> {
            var hero = level.markers(MarkerKind.HERO).getFirst();
            var reached = new HashSet<Integer>();
            var next = new ArrayDeque<>(List.of(hero.g() * level.width() + hero.f()));
            while (!next.isEmpty()) {
                int tile = next.poll(), f = tile % level.width(), g = tile / level.width();
                if (level.solid(f, g) || !reached.add(tile)) continue;
                for (int d = 0; d < 4; d++) next.add((g + DG[d]) * level.width() + f + DF[d]);
            }
            for (int tile : land(level))
                assertTrue(reached.contains(tile) || level.solid(tile % level.width(), tile / level.width()),
                    terrain.id() + " cuts off " + tile);
        });
    }

    @Test
    void sitesAreAllThereAndApart() {
        everywhere((terrain, level) -> {
            var sites = terrain.sites();
            assertEquals(1, level.markers(MarkerKind.HERO).size());
            assertEquals(sites.chests(), level.markers(MarkerKind.CHEST).size(), terrain.id());
            int mobs = level.markers(MarkerKind.MOB).size();
            assertTrue(mobs >= sites.camps() * sites.minMobs() && mobs <= sites.camps() * sites.maxMobs(), "mobs " + mobs);
            var spots = new HashSet<Integer>();
            for (var marker : level.markers()) {
                assertFalse(level.solid(marker.f(), marker.g()), marker.toString());
                assertTrue(spots.add(marker.g() * level.width() + marker.f()), "two markers at " + marker);
            }
            var alone = level.markers().stream().filter(m -> m.kind() != MarkerKind.MOB).toList();
            for (var a : alone)
                for (var b : alone) if (a != b) assertTrue(distance(a, b) >= sites.spacing(), a + " " + b);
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
                assertNull(level.deco(f, g), "path overgrown at " + f + ", " + g);
                for (int d = 0; d < 4; d++) {
                    if (!leaves(level, f, g, d)) continue;
                    assertTrue(leaves(level, f + DF[d], g + DG[d], (d + 2) % 4), "path breaks off at " + f + ", " + g);
                    next.add((g + DG[d]) * level.width() + f + DF[d]);
                }
            }
            int tiles = 0;
            for (int tile : land(level)) if (path(level, tile % level.width(), tile / level.width()) != null) tiles++;
            assertEquals(tiles, walked.size(), "some path is apart from the rest");
            for (var chest : level.markers(MarkerKind.CHEST))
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

    @Test
    void obstaclesAndDecorationsCoverAboutWhatWasAskedFor() {
        everywhere((terrain, level) -> {
            int land = land(level).size();
            for (var scatter : terrain.obstacles()) {
                double cover = tiles(level, (f, g) -> level.column(f, g).contains(scatter.kind().blocks().getFirst()))
                    / (double) land;
                assertTrue(cover > scatter.cover() * 0.6 && cover < scatter.cover() * 1.3,
                    terrain.id() + " " + scatter + " covers " + cover);
            }
            for (var scatter : terrain.decos()) {
                double cover = tiles(level, (f, g) -> level.deco(f, g) == scatter.kind()) / (double) land;
                assertTrue(cover > scatter.cover() * 0.6 && cover < scatter.cover() * 1.3,
                    terrain.id() + " " + scatter + " covers " + cover);
            }
        });
    }

    /**
     * Obstacles thick enough to wall land in are thinned until all of it is reached; also a small, straight, flat map
     * with too little room for its sites.
     */
    @Test
    void extremeTerrainStillWorks() {
        var orcs = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1)));
        var tiny = TerrainDef.builder("tiny").size(20, 14).outline(new Outline(0, 5)).hills(new Hills(5, 1, 0, 0))
            .sites(new Sites(8, 10, 9, 9, orcs, 10, Terrains.MEADOW.sites().chest()))
            .obstacle(Scatter.even(Obstacles.TREE, 0.6)).build();
        var bare = TerrainDef.builder("bare").sites(new Sites(14, 0, 1, 1, orcs, 0, Terrains.MEADOW.sites().chest())).build();
        for (long seed = 0; seed < SEEDS; seed++) {
            var level = TerrainGenerator.level(tiny, seed);
            assertEquals(18 * 12, land(level).size());
            assertFalse(level.markers(MarkerKind.MOB).isEmpty());
            assertEquals(1, TerrainGenerator.level(bare, seed).markers().size());
        }
    }

    @Test
    void aBigLevelFitsInOneMessage() {
        var big = TerrainDef.builder("big").size(200, 200).obstacle(new Scatter<>(Obstacles.TREE, 0.1, 0.25, 14))
            .deco(new Scatter<>(Decos.GRASS, 0.12, 0.4, 12)).build();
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
        return !stack.isEmpty() && stack.getFirst() != Blocks.BARRIER;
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
        for (var block : level.column(f, g)) if (!block.solid()) top += block.height();
        return top - Level.FLOOR_H;
    }

    /**
     * The letters of the edges the path on (f, g) leaves by, or null for no path.
     */
    private static String path(Level level, int f, int g) {
        for (BlockDef block : level.column(f, g))
            if (block.id().startsWith("grass_path_")) return block == Blocks.GRASS_PATH_CROSS ? EDGES
                : block.id().substring("grass_path_".length());
        return null;
    }

    private static boolean leaves(Level level, int f, int g, int d) {
        var path = path(level, f, g);
        return path != null && path.indexOf(EDGES.charAt(d)) >= 0;
    }
}
