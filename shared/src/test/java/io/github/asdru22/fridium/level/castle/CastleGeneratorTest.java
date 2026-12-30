package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.LevelFormat;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.SpawnPool;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.Fittings;
import io.github.asdru22.fridium.content.terrain.Garrison;
import io.github.asdru22.fridium.content.terrain.Span;
import io.github.asdru22.fridium.content.terrain.Terrains;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.random.Seeds;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Predicate;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class CastleGeneratorTest {
    private static final int SEEDS = 200;
    private static final CastleDef CASTLE = Terrains.CASTLE;

    private static List<Level> levels;
    private static List<CastleLayout> layouts;
    /**
     * The layouts of {@link #levels}, rolled again from the same part of the seed; {@link #layouts} are others.
     */
    private static List<CastleLayout> built;

    @BeforeAll
    static void generate() {
        levels = LongStream.range(0, SEEDS).parallel().mapToObj(CASTLE::level).toList();
        layouts = LongStream.range(0, SEEDS).parallel()
            .mapToObj(seed -> CastleLayout.roll(CASTLE, 0, new SplittableRandom(seed))).toList();
        built = LongStream.range(0, SEEDS).parallel()
            .mapToObj(seed -> CastleLayout.roll(CASTLE, 0, new SplittableRandom(Seeds.of(seed, "layout")))).toList();
    }

    @Test
    void theSeedDecidesTheLevel() {
        assertEquals(LevelFormat.writeCompact(levels.get(1)), LevelFormat.writeCompact(CASTLE.level(1)));
        assertNotEquals(LevelFormat.writeCompact(levels.get(1)), LevelFormat.writeCompact(levels.get(2)));
    }

    @Test
    void theWayIsAChainOfRoomsWithSideRoomsOffIt() {
        for (var layout : layouts) {
            int halls = layout.way() - 2, sides = layout.rooms.size() - layout.way();
            assertTrue(halls >= CASTLE.halls().min() && halls <= CASTLE.halls().max(), "halls " + halls);
            assertTrue(sides >= CASTLE.sides().min() && sides <= CASTLE.sides().max(), "sides " + sides);
            for (int i = 0; i < layout.end(); i++) assertTrue(layout.passages.get(i).joins(i, i + 1), "way breaks off at " + i);
            // Nothing else leads into the first and the last room.
            assertEquals(1, layout.passagesOf(layout.start()).size());
            assertEquals(1, layout.passagesOf(layout.end()).size());
        }
    }

    @Test
    void theWayTurnsAndNeverGoesBack() {
        for (var layout : layouts) {
            var headings = layout.rooms.subList(0, layout.way()).stream().map(Room::heading).toList();
            assertTrue(new HashSet<>(headings).size() > 1, "straight way");
            for (int i = 1; i < headings.size(); i++) assertNotEquals(headings.get(i - 1).opposite(), headings.get(i));
        }
    }

    /**
     * Not too linear: most castles have a loop, but none skips more than a room or two of the way.
     */
    @Test
    void loopsAreCommonAndSkipLittle() {
        int looped = 0;
        for (var layout : layouts) {
            int loops = layout.passages.size() - (layout.rooms.size() - 1);
            assertTrue(loops >= 0 && loops <= CASTLE.loops(), "loops " + loops);
            if (loops > 0) looped++;
            for (var passage : layout.passages)
                assertTrue(Math.abs(layout.rooms.get(passage.from()).at() - layout.rooms.get(passage.to()).at()) <= 2);
        }
        assertTrue(looped > SEEDS / 2, looped + " of " + SEEDS + " castles have a loop");
    }

    @Test
    void floorsThatAreNotJoinedAreApart() {
        for (var layout : layouts) {
            for (int a = 0; a < layout.rooms.size(); a++) {
                for (int b = 0; b < a; b++)
                    assertFalse(layout.rooms.get(a).area().grown(2).overlaps(layout.rooms.get(b).area()), a + " touches " + b);
                for (var passage : layout.passages)
                    assertEquals(passage.joins(a), passage.area().grown(1).overlaps(layout.rooms.get(a).area()));
            }
        }
    }

    @Test
    void barriersCloseTheCastleOff() {
        for (var level : levels) {
            for (int f = 0; f < level.width(); f++)
                for (int g = 0; g < level.height(); g++) {
                    if (level.closed(f, g)) continue;
                    assertEquals(Level.FLOOR_H, level.top(f, g));
                    for (int df = -1; df <= 1; df++)
                        for (int dg = -1; dg <= 1; dg++)
                            assertFalse(level.column(f + df, g + dg).isEmpty(), "open edge at " + f + ", " + g);
                }
        }
    }

    /**
     * And without a step on spikes or over a vase.
     */
    @Test
    void everyFloorTileIsReachedFromWhereHeroesAppear() {
        for (var level : levels) {
            var reached = walk(level, t -> bare(level, t)).keySet();
            for (int f = 0; f < level.width(); f++)
                for (int g = 0; g < level.height(); g++) {
                    var tile = new Tile(f, g);
                    assertTrue(!bare(level, tile) || reached.contains(tile), "cut off at " + f + ", " + g);
                }
        }
    }

    @Test
    void vasesStandAlongTheWallsOfHallsAndSideRooms() {
        int inHalls = 0;
        for (int i = 0; i < SEEDS; i++) {
            var level = levels.get(i);
            var layout = built.get(i);
            int found = 0;
            for (int r = 0; r < layout.rooms.size(); r++) {
                var area = layout.rooms.get(r).area();
                var vases = area.tiles().stream().filter(t -> has(level, t.f(), t.g(), Blocks.VASE)).toList();
                assertTrue(vases.stream().noneMatch(area.grown(-1)::contains), "off the wall");
                boolean side = r >= layout.way(), hall = r > layout.start() && r < layout.end();
                var count = side ? CASTLE.fittings().sideVases() : hall ? CASTLE.fittings().hallVases() : new Span(0, 0);
                assertTrue(vases.size() >= count.min() && vases.size() <= count.max(), vases.size() + " in room " + r);
                found += vases.size();
                if (hall) inHalls += vases.size();
            }
            assertEquals(count(level, Blocks.VASE), found, "a vase in a passage");
        }
        assertTrue(inHalls > SEEDS, "vases in all halls: " + inHalls);
    }

    @Test
    void someSideRoomsHaveAPatchOfSpikesAndNothingElseHas() {
        double spiked = 0, sides = 0;
        for (int i = 0; i < SEEDS; i++) {
            var level = levels.get(i);
            var layout = built.get(i);
            int found = 0;
            for (var room : layout.rooms.subList(layout.way(), layout.rooms.size())) {
                sides++;
                var spikes = new HashSet<>(room.area().tiles());
                spikes.removeIf(t -> !has(level, t.f(), t.g(), Blocks.SPIKES));
                if (spikes.isEmpty()) continue;
                spiked++;
                found += spikes.size();
                var size = CASTLE.fittings().spikes();
                assertTrue(spikes.size() >= size.min() && spikes.size() <= size.max(), "patch of " + spikes.size());
                for (var tile : spikes)
                    assertTrue(Stream.of(Heading.values()).anyMatch(h -> spikes.contains(tile.step(h, 1))), "alone " + tile);
            }
            assertEquals(count(level, Blocks.SPIKES), found, "spikes on the way");
        }
        assertEquals(CASTLE.fittings().spiked(), spiked / sides, 0.08);
    }

    @Test
    void theCarpetLeadsFromTheStartToTheDoor() {
        for (var level : levels) {
            var carpet = walk(level, t -> level.column(t.f(), t.g()).equals(Blocks.stack(Blocks.CASTLE_CARPET)));
            assertTrue(carpet.containsKey(at(level.props(Props.DOOR).getFirst())));
            int all = 0;
            for (int f = 0; f < level.width(); f++)
                for (int g = 0; g < level.height(); g++) if (has(level, f, g, Blocks.CASTLE_CARPET)) all++;
            assertEquals(all, carpet.size(), "some carpet is apart from the rest");
        }
    }

    @Test
    void theDoorLeansOnABackWallFarFromTheStart() {
        for (var level : levels) {
            assertEquals(1, level.markers(MarkerKind.HERO).size());
            assertEquals(1, level.props(Props.DOOR).size());
            var door = level.props(Props.DOOR).getFirst();
            boolean back = door.turn() == 0;
            assertTrue(back || door.turn() == 3, "turned " + door.turn());
            assertTrue(has(level, back ? door.f() : door.f() + 1, back ? door.g() + 1 : door.g(), Blocks.WALL));
            int steps = walk(level, t -> !level.closed(t.f(), t.g())).get(at(door));
            assertTrue(steps > 60, "door " + steps + " steps away");
        }
    }

    @Test
    void allThatIsPlacedStandsOnFreeFloorOfItsOwn() {
        for (var level : levels) {
            var spots = new HashSet<Tile>();
            for (var placed : level.placed()) {
                assertFalse(level.closed(placed.f(), placed.g()), placed.toString());
                assertTrue(spots.add(at(placed)), "two things at " + placed);
                assertTrue(bare(level, at(placed)), "on something at " + placed);
            }
            assertFalse(level.props(Props.CHEST).isEmpty());
        }
    }

    /**
     * Camps are fought one at a time: a mob of one gives up before it is led to another. Heroes appear out of reach.
     */
    @Test
    void campsAreApartAndMostRoomsHaveOne() {
        double camps = 0, rooms = 0;
        for (int i = 0; i < SEEDS; i++) {
            var mobs = new ArrayList<>(levels.get(i).markers(MarkerKind.MOB).stream().map(CastleGeneratorTest::at).toList());
            var hero = at(levels.get(i).markers(MarkerKind.HERO).getFirst());
            for (var a : mobs) {
                assertTrue(a.distance(hero) > 9, "mob by the start");
                for (var b : mobs) assertTrue(a.distance(b) < 3 || a.distance(b) > 9, a + " and " + b);
            }
            while (!mobs.isEmpty()) {
                var first = mobs.getFirst();
                mobs.removeIf(m -> m.distance(first) < 3);
                camps++;
            }
            rooms += layouts.get(i).rooms.size() - 1;
        }
        assertTrue(camps / rooms > 0.6, "camps in " + camps / rooms + " of the rooms");
    }

    @Test
    void smallAndBigCastlesWork() {
        var orcs = new SpawnPool("orcs", List.of(new SpawnPool.Entry(Enemies.ORC, 1)));
        var one = new Span(1, 1);
        var none = new Span(0, 0);
        var five = new Span(5, 5);
        var tiny = new CastleDef("tiny", one, five, five, five, none, five, 0, 0, new Span(2, 2),
            new Garrison(orcs, 3, none, none, none), Fittings.NONE, LootTables.CHEST);
        var big = new CastleDef("big", new Span(14, 14), new Span(17, 17), new Span(9, 9), new Span(15, 15), new Span(14, 14),
            new Span(9, 9), 0.5, 5, new Span(6, 6), new Garrison(orcs, 12, five, five, five),
            new Fittings(five, five, 1, five), LootTables.CHEST);
        for (long seed = 0; seed < 20; seed++) {
            assertEquals(3, tiny.level(seed).placed().size());
            int size = LevelFormat.writeCompact(big.level(seed)).length();
            assertTrue(size < Network.OBJECT_BUFFER / 2, "level of " + size);
        }
    }

    /**
     * Steps from where heroes appear to each tile reached over tiles that are {@code open}, going straight only.
     */
    private static Map<Tile, Integer> walk(Level level, Predicate<Tile> open) {
        var steps = new HashMap<Tile, Integer>();
        var start = at(level.markers(MarkerKind.HERO).getFirst());
        steps.put(start, 0);
        var next = new ArrayDeque<>(Set.of(start));
        while (!next.isEmpty()) {
            var tile = next.poll();
            for (var heading : Heading.values()) {
                var beside = tile.step(heading, 1);
                if (open.test(beside) && steps.putIfAbsent(beside, steps.get(tile) + 1) == null) next.add(beside);
            }
        }
        return steps;
    }

    /**
     * Whether one may walk on {@code tile} without climbing or getting hurt.
     */
    private static boolean bare(Level level, Tile tile) {
        return !level.closed(tile.f(), tile.g()) && !has(level, tile.f(), tile.g(), Blocks.VASE)
            && !has(level, tile.f(), tile.g(), Blocks.SPIKES);
    }

    private static int count(Level level, BlockDef block) {
        int count = 0;
        for (int f = 0; f < level.width(); f++) for (int g = 0; g < level.height(); g++) if (has(level, f, g, block)) count++;
        return count;
    }

    private static Tile at(Placed thing) {
        return new Tile(thing.f(), thing.g());
    }

    private static boolean has(Level level, int f, int g, BlockDef block) {
        return level.column(f, g).contains(block.state());
    }
}
