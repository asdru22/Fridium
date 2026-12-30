package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.level.area.DoorSpot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.SplittableRandom;

/**
 * What stands on each tile of a {@link CastleLayout}: floor in its rooms and passages, an invisible barrier around it, a
 * piece of wall behind each door, a carpet from where heroes appear along the way to the door out, so it can be told from
 * the side rooms, and two rows of pillars in each hall. Pillars stand clear of the edge, each other and the ways in, and
 * never on the carpet, so every other floor tile is reached.
 */
final class CastlePlan {
    /**
     * Tiles from a pillar to the next in its row.
     */
    private static final int PILLAR_SPACING = 3;
    /**
     * What a door leans on, by the wall behind it: only ways up f and g, whose walls face the unturned view.
     */
    private static final List<DoorSide> DOOR_SIDES = List.of(new DoorSide(Heading.G_UP, DoorSpot.BACK),
        new DoorSide(Heading.F_UP, DoorSpot.SIDE));

    final int width, height;
    /**
     * The middle of the first room, where heroes appear if no door leads in.
     */
    final Tile start;
    /**
     * The door out.
     */
    final DoorSpot door;
    /**
     * Every door by its room: the door out, and what {@link #enter} and {@link #branch} put.
     */
    private final Map<Integer, DoorSpot> doors = new HashMap<>();
    private final CastleLayout layout;
    private final boolean[][] floor, carpet, pillar, walls;

    CastlePlan(CastleLayout layout, SplittableRandom rng) {
        this.layout = layout;
        // One more for the barrier.
        width = layout.rooms.stream().mapToInt(r -> r.area().f1()).max().orElseThrow() + 2;
        height = layout.rooms.stream().mapToInt(r -> r.area().g1()).max().orElseThrow() + 2;
        floor = new boolean[width][height];
        carpet = new boolean[width][height];
        pillar = new boolean[width][height];
        walls = new boolean[width][height];
        for (var room : layout.rooms) fill(floor, room.area());
        for (var passage : layout.passages) fill(floor, passage.area());

        start = layout.rooms.get(layout.start()).area().middle();
        door = putDoor(layout.end(), layout.rooms.get(layout.end()).heading(), rng);

        layCarpet(door.turn() == DoorSpot.BACK ? Heading.G_UP : Heading.F_UP);
        for (int i = layout.start() + 1; i <= layout.end(); i++) raisePillars(i);
    }

    /**
     * Puts the door heroes come in by in the first room, with carpet from it to {@link #start}.
     */
    DoorSpot enter(SplittableRandom rng) {
        var out = layout.passagesOf(layout.start()).getFirst().heading();
        var entrance = putDoor(layout.start(), out.opposite(), rng);
        line(Tile.of(entrance.at()), start);
        return entrance;
    }

    /**
     * Puts a door in each of {@code count} side rooms that lead nowhere else, of which there must be as many.
     */
    List<DoorSpot> branch(int count, SplittableRandom rng) {
        var rooms = new ArrayList<>(layout.deadEnds());
        Collections.shuffle(rooms, Random.from(rng));
        return rooms.subList(0, count).stream()
            .map(room -> putDoor(room, layout.rooms.get(room).heading(), rng)).toList();
    }

    /**
     * Puts a door in room {@code room}, which has one way in and is entered going {@code entered}: in the middle of a
     * wall.
     */
    private DoorSpot putDoor(int room, Heading entered, SplittableRandom rng) {
        var side = doorSide(entered, rng);
        var area = layout.rooms.get(room).area();
        var wall = side.wall();
        var at = area.edge(wall, (area.firstLine(wall) + area.lastLine(wall)) / 2);
        var spot = new DoorSpot(at.spot(), side.turn());
        doors.put(room, spot);
        for (var behind : spot.wall()) walls[behind.f()][behind.g()] = true;
        return spot;
    }

    /**
     * The wall across the room from its entrance if a door may lean on it, else another one the entrance is not in.
     */
    private static DoorSide doorSide(Heading entered, SplittableRandom rng) {
        var free = DOOR_SIDES.stream().filter(s -> s.wall() != entered.opposite()).toList();
        return free.stream().filter(s -> s.wall() == entered).findFirst().orElseGet(() -> free.get(rng.nextInt(free.size())));
    }

    /**
     * Whether something may stand on {@code tile}: floor with no pillar on it.
     */
    boolean open(Tile tile) {
        return is(floor, tile) && !is(pillar, tile);
    }

    boolean carpet(Tile tile) {
        return is(carpet, tile);
    }

    /**
     * Where room {@code room} is entered and left: the tiles in front of its passages, and its door.
     */
    List<Tile> ways(int room) {
        var ways = new ArrayList<Tile>();
        for (var passage : layout.passagesOf(room)) ways.add(passage.mouth(room));
        doorOf(room).ifPresent(door -> ways.add(Tile.of(door.at())));
        return ways;
    }

    /**
     * The door in room {@code room}, if it has one.
     */
    Optional<DoorSpot> doorOf(int room) {
        return Optional.ofNullable(doors.get(room));
    }

    /**
     * The blocks of tile (f, g), bottom first; none away from the castle.
     */
    List<BlockState> column(int f, int g) {
        var tile = new Tile(f, g);
        if (is(pillar, tile)) return Blocks.stack(Blocks.CASTLE_FLOOR, Blocks.WALL, Blocks.WALL, Blocks.BARRIER);
        if (is(carpet, tile)) return Blocks.stack(Blocks.CASTLE_CARPET);
        if (is(floor, tile)) return Blocks.stack(Blocks.CASTLE_FLOOR);
        if (is(walls, tile)) return DoorSpot.WALL;
        for (int df = -1; df <= 1; df++)
            for (int dg = -1; dg <= 1; dg++)
                if (is(floor, new Tile(f + df, g + dg))) return Blocks.stack(Blocks.BARRIER);
        return List.of();
    }

    private void layCarpet(Heading doorWall) {
        var at = start;
        for (int i = layout.start(); i <= layout.end(); i++) {
            var room = layout.rooms.get(i);
            if (i == layout.end()) {
                lay(at, room.heading(), Tile.of(door.at()), doorWall);
                return;
            }
            var on = layout.passages.get(i);
            lay(at, room.heading(), on.mouth(i), on.heading());
            at = on.mouth(i + 1);
            line(on.mouth(i), at);
        }
    }

    /**
     * Carpet from {@code from}, reached going {@code in}, to {@code to}, left going {@code out}: one bend, or if both
     * go along the same axis two, halfway.
     */
    private void lay(Tile from, Heading in, Tile to, Heading out) {
        boolean along = in.alongF();
        if (in.alongF() != out.alongF()) {
            var bend = along ? new Tile(to.f(), from.g()) : new Tile(from.f(), to.g());
            line(from, bend);
            line(bend, to);
            return;
        }
        int half = along ? (from.f() + to.f()) / 2 : (from.g() + to.g()) / 2;
        Tile first = along ? new Tile(half, from.g()) : new Tile(from.f(), half);
        Tile second = along ? new Tile(half, to.g()) : new Tile(to.f(), half);
        line(from, first);
        line(first, second);
        line(second, to);
    }

    /**
     * Carpet on the straight line from {@code a} to {@code b}, both included.
     */
    private void line(Tile a, Tile b) {
        fill(carpet, new Area(Math.min(a.f(), b.f()), Math.min(a.g(), b.g()), Math.max(a.f(), b.f()), Math.max(a.g(), b.g())));
    }

    /**
     * Two rows along the hall, a tile off its long walls, as long as the hall allows and centred on it.
     */
    private void raisePillars(int index) {
        var room = layout.rooms.get(index);
        var area = room.area();
        var heading = room.heading();
        var across = heading.turned(1);
        int length = area.lastLine(across) - area.firstLine(across) + 1;
        int gaps = (length - 3) / PILLAR_SPACING;
        int before = (length - 1 - gaps * PILLAR_SPACING) / 2;
        var ways = ways(index);
        for (int line : new int[]{area.firstLine(heading) + 1, area.lastLine(heading) - 1})
            for (int i = 0; i <= gaps; i++) {
                var tile = area.edge(heading, line).step(heading, -before - i * PILLAR_SPACING);
                if (carpet(tile) || ways.stream().anyMatch(way -> new Area(way.f(), way.g(), way.f(), way.g()).grown(1).contains(tile)))
                    continue;
                pillar[tile.f()][tile.g()] = true;
            }
    }

    private boolean is(boolean[][] tiles, Tile tile) {
        return tile.f() >= 0 && tile.g() >= 0 && tile.f() < width && tile.g() < height && tiles[tile.f()][tile.g()];
    }

    private static void fill(boolean[][] tiles, Area area) {
        for (int f = area.f0(); f <= area.f1(); f++) for (int g = area.g0(); g <= area.g1(); g++) tiles[f][g] = true;
    }

    /**
     * The way to a wall a door may lean on, and the quarter turns it then has.
     */
    private record DoorSide(Heading wall, int turn) {
    }
}
