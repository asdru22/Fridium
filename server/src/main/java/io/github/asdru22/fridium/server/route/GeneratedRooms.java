package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.terrain.Span;
import io.github.asdru22.fridium.level.area.DoorSpot;
import io.github.asdru22.fridium.level.area.Spot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.BiConsumer;

/**
 * Builds a room of the run from its seed alone, a side room or, should its big area or its hand-made map fail, any
 * other: a grass room of a rolled size with an invisible barrier around it, where heroes appear in the middle, a door per
 * exit on the two back edges (+g and +f), named for its exit and leaning on a piece of wall, a few pillars, and the
 * markers of what the room holds ({@link Route#contents}). Pillars never touch each other or the edge, so every floor
 * tile stays reachable. Answers every request. Pure.
 */
public final class GeneratedRooms implements RoomSource {
    /**
     * Which layout this builds. Raise it with any change that builds another level from the same request, so a saved
     * room's state, kept by marker tile, is dropped rather than applied to other tiles.
     */
    static final int VERSION = 10;
    /**
     * The pin of every room built here.
     */
    public static final String PIN = "generated:" + VERSION;
    /**
     * Floor tiles across a spine room or a campfire room, each way, at least and at most.
     */
    static final int SPINE_MIN = 9, SPINE_MAX = 13;
    /**
     * Floor tiles across a branch room, each way, at least and at most: branch rooms are smaller.
     */
    static final int BRANCH_MIN = 7, BRANCH_MAX = 11;
    /**
     * Floor tiles across a room of each kind, each way, and its pillars. The boss's has room to charge around four
     * pillars he brings down.
     */
    private static final Map<RoomKind, Shape> SHAPES = new EnumMap<>(Map.of(
        RoomKind.AREA, new Shape(new Span(SPINE_MIN, SPINE_MAX), Plan::scatter),
        RoomKind.CAMPFIRE, new Shape(new Span(SPINE_MIN, SPINE_MAX), Plan::scatter),
        RoomKind.SIDE, new Shape(new Span(BRANCH_MIN, BRANCH_MAX), Plan::scatter),
        RoomKind.BOSS, new Shape(new Span(17, 21), Plan::arena)));
    /**
     * Tiles from one door to the next along an edge, at least.
     */
    static final int DOOR_SPACING = 3;
    /**
     * Tiles, counted as king moves, a piece that stands {@link Piece#away} stays from where heroes appear while the
     * room has room for it.
     */
    static final int AWAY_DISTANCE = 3;
    /**
     * Floor tiles per pillar, about.
     */
    private static final int TILES_PER_PILLAR = 30;
    /**
     * Tiles, along each axis, from the middle of a boss's room to each of its pillars.
     */
    private static final int ARENA_REACH = 4;
    /**
     * The blocks of a floor tile, and of one with a tuft of grass.
     */
    private static final List<BlockState> FLOOR = Blocks.stack(Blocks.GRASS),
        OVERGROWN = Blocks.stack(Blocks.GRASS, Blocks.TALL_GRASS);
    /**
     * The blocks of a pillar no boss brings down.
     */
    private static final List<BlockState> PILLAR = Blocks.stack(Blocks.WALL, Blocks.WALL);
    /**
     * Chance a free floor tile gets a tuft of grass.
     */
    private static final double GRASS_CHANCE = 0.08;

    @Override
    public Optional<BuiltRoom> answer(RoomRequest request) {
        return Optional.of(new BuiltRoom(level(request), PIN));
    }

    /**
     * The level of {@code request}'s room.
     *
     * @throws IllegalArgumentException if its doors do not fit
     */
    public Level level(RoomRequest request) {
        var room = request.room();
        var rng = new SplittableRandom(request.seed());
        var exits = request.exits();
        var shape = SHAPES.get(request.kind());
        int width = shape.size.roll(rng) + 2, height = shape.size.roll(rng) + 2;
        var plan = new Plan(width, height);
        var b = Level.builder(width, height);

        var spots = doorSpots(exits.size(), width, height, rng);
        shuffle(spots, rng);
        for (int i = 0; i < exits.size(); i++) {
            var spot = spots.get(i);
            b.mark(spot.marker(exits.get(i).name()));
            plan.keep(spot.at().f(), spot.at().g());
            // The tile in front of the door, where heroes gather.
            plan.keep(spot.front().f(), spot.front().g());
        }

        int heroF = width / 2, heroG = height / 2;
        b.mark(new Marker(MarkerKind.HERO, heroF, heroG));
        for (int df = -1; df <= 1; df++) for (int dg = -1; dg <= 1; dg++) plan.keep(heroF + df, heroG + dg);

        shape.pillars.accept(plan, rng);

        var contents = request.contents();
        var pools = new ArrayList<String>();
        for (var content : contents.held())
            for (var cluster : content.clusters(request, rng)) {
                int[] first = null;
                for (var piece : cluster.pieces()) {
                    if (piece.pool() != null && !pools.contains(piece.pool().name())) {
                        pools.add(piece.pool().name());
                        b.pool(piece.pool());
                    }
                    int[] at = first == null
                        ? plan.place(piece.away(), cluster.pieces().size() - 1, heroF, heroG, rng)
                        : plan.placeBy(first, piece.away(), heroF, heroG, rng);
                    if (first == null) first = at;
                    b.mark(new Marker(piece.kind(), at[0], at[1], piece.ref()));
                }
            }

        for (int f = 0; f < width; f++)
            for (int g = 0; g < height; g++) {
                if (plan.brittle[f][g]) {
                    b.column(f, g, Blocks.stack(Blocks.GRASS, Blocks.PILLAR, Blocks.BARRIER));
                    continue;
                }
                if (plan.edge(f, g)) {
                    b.column(f, g, Blocks.stack(Blocks.BARRIER));
                    continue;
                }
                if (plan.pillar(f, g)) {
                    b.column(f, g, PILLAR);
                    continue;
                }
                boolean overgrown = plan.free(f, g) && rng.nextDouble() < GRASS_CHANCE;
                b.column(f, g, overgrown ? OVERGROWN : FLOOR);
            }
        for (var spot : spots)
            for (var behind : spot.wall()) b.column(behind.f(), behind.g(), DoorSpot.WALL);
        return b.build();
    }

    /**
     * Where {@code count} doors stand in a room of {@code width} by {@code height} tiles, barrier included: on the floor
     * tiles along the edge at +g, then along the one at +f, {@link #DOOR_SPACING} apart, away from the corner where the
     * two meet.
     *
     * @throws IllegalArgumentException if they do not fit
     */
    static List<DoorSpot> doorSpots(int count, int width, int height, SplittableRandom rng) {
        // Back edge: f from 2 to width - 4; side edge: g from 2 to height - 3. Neither reaches the corner tile's
        // neighbours of the other, so no two doors share the tile in front of them.
        int backLength = width - 5, sideLength = height - 4;
        int backRoom = capacity(backLength), sideRoom = capacity(sideLength);
        if (count > backRoom + sideRoom)
            throw new IllegalArgumentException(count + " doors do not fit in " + width + "x" + height);
        int back = rng.nextInt(Math.max(0, count - sideRoom), Math.min(count, backRoom) + 1);
        var spots = new ArrayList<DoorSpot>(count);
        for (int p : along(back, backLength, rng)) spots.add(new DoorSpot(new Spot(2 + p, height - 2), DoorSpot.BACK));
        for (int p : along(count - back, sideLength, rng)) spots.add(new DoorSpot(new Spot(width - 2, 2 + p), DoorSpot.SIDE));
        return spots;
    }

    /**
     * Most doors {@link #DOOR_SPACING} apart on a row of {@code length} tiles.
     */
    private static int capacity(int length) {
        return length <= 0 ? 0 : (length - 1) / DOOR_SPACING + 1;
    }

    /**
     * {@code count} places on a row of {@code length} tiles, from 0, at least {@link #DOOR_SPACING} apart, in order,
     * every such choice as likely: picks distinct places on the row shortened by the gaps, then spreads them out.
     */
    private static int[] along(int count, int length, SplittableRandom rng) {
        if (count == 0) return new int[0];
        int room = length - (DOOR_SPACING - 1) * (count - 1);
        var places = new int[room];
        for (int i = 0; i < room; i++) places[i] = i;
        for (int i = 0; i < count; i++) {
            int j = rng.nextInt(i, room);
            int t = places[i];
            places[i] = places[j];
            places[j] = t;
        }
        var picked = Arrays.copyOf(places, count);
        Arrays.sort(picked);
        for (int i = 0; i < count; i++) picked[i] += (DOOR_SPACING - 1) * i;
        return picked;
    }

    private static <T> void shuffle(List<T> list, SplittableRandom rng) {
        for (int i = list.size() - 1; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            list.set(j, list.set(i, list.get(j)));
        }
    }

    /**
     * What a kind of room is built like.
     *
     * @param size    floor tiles across, each way
     * @param pillars raises its pillars, before anything but its doors has a place
     */
    private record Shape(Span size, BiConsumer<Plan, SplittableRandom> pillars) {
    }

    /**
     * Which tiles of the room are its edge or a pillar, which are kept clear (doors, the tiles in front of them, where
     * heroes appear) and which hold a marker already.
     */
    private static final class Plan {
        private final int width, height;
        private final boolean[][] blocked, kept, taken;
        /**
         * Which of the pillars a boss brings down.
         */
        private final boolean[][] brittle;

        Plan(int width, int height) {
            this.width = width;
            this.height = height;
            blocked = new boolean[width][height];
            kept = new boolean[width][height];
            taken = new boolean[width][height];
            brittle = new boolean[width][height];
            for (int f = 0; f < width; f++)
                for (int g = 0; g < height; g++) blocked[f][g] = edge(f, g);
        }

        boolean edge(int f, int g) {
            return f == 0 || g == 0 || f == width - 1 || g == height - 1;
        }

        boolean pillar(int f, int g) {
            return blocked[f][g] && !edge(f, g);
        }

        boolean free(int f, int g) {
            return !blocked[f][g] && !kept[f][g] && !taken[f][g];
        }

        void keep(int f, int g) {
            kept[f][g] = true;
        }

        /**
         * Raises a few pillars anywhere.
         */
        void scatter(SplittableRandom rng) {
            int floor = (width - 2) * (height - 2);
            int pillars = rng.nextInt(floor / TILES_PER_PILLAR + 1);
            for (int i = 0; i < pillars; i++) pillar(rng);
        }

        /**
         * Raises four pillars that may fall, one in each quarter of the room, with room to charge between them.
         */
        void arena(SplittableRandom rng) {
            for (int f : new int[]{width / 2 - ARENA_REACH, width / 2 + ARENA_REACH})
                for (int g : new int[]{height / 2 - ARENA_REACH, height / 2 + ARENA_REACH})
                    blocked[f][g] = brittle[f][g] = true;
        }

        /**
         * Raises a pillar on a free tile none of whose eight neighbours is the edge or a pillar, if there is one.
         */
        void pillar(SplittableRandom rng) {
            var spots = new ArrayList<int[]>();
            for (int f = 2; f < width - 2; f++)
                for (int g = 2; g < height - 2; g++) if (free(f, g) && alone(f, g)) spots.add(new int[]{f, g});
            if (spots.isEmpty()) return;
            var at = spots.get(rng.nextInt(spots.size()));
            blocked[at[0]][at[1]] = true;
        }

        private boolean alone(int f, int g) {
            for (int df = -1; df <= 1; df++) for (int dg = -1; dg <= 1; dg++) if (blocked[f + df][g + dg]) return false;
            return true;
        }

        /**
         * A free tile for a marker, now taken, with at least {@code company} of its eight neighbours fit for the same
         * marker while there is such a tile, so what joins it ({@link #placeBy}) finds room.
         *
         * @throws IllegalStateException if no tile is free
         */
        int[] place(boolean away, int company, int heroF, int heroG, SplittableRandom rng) {
            var spots = spots(away, heroF, heroG);
            var roomy = spots.stream()
                .filter(a -> spots.stream().filter(b -> a != b && distance(a, b) <= 2).count() >= company).toList();
            return take(roomy.isEmpty() ? spots : roomy, rng);
        }

        /**
         * The free tile nearest to {@code first} for a marker, now taken, any of them if several are as near.
         *
         * @throws IllegalStateException if no tile is free
         */
        int[] placeBy(int[] first, boolean away, int heroF, int heroG, SplittableRandom rng) {
            var spots = spots(away, heroF, heroG);
            int nearest = spots.stream().mapToInt(at -> distance(first, at)).min().orElseThrow();
            return take(spots.stream().filter(at -> distance(first, at) == nearest).toList(), rng);
        }

        /**
         * Tiles between {@code a} and {@code b}, squared: 1 for a side, 2 for a corner neighbour.
         */
        private static int distance(int[] a, int[] b) {
            int df = a[0] - b[0], dg = a[1] - b[1];
            return df * df + dg * dg;
        }

        private int[] take(List<int[]> spots, SplittableRandom rng) {
            var at = spots.get(rng.nextInt(spots.size()));
            taken[at[0]][at[1]] = true;
            return at;
        }

        /**
         * The free tiles a marker may stand on; if {@code away}, those at least {@link #AWAY_DISTANCE} from where heroes
         * appear, ({@code heroF}, {@code heroG}), while there are any.
         *
         * @throws IllegalStateException if no tile is free
         */
        private List<int[]> spots(boolean away, int heroF, int heroG) {
            var far = new ArrayList<int[]>();
            var any = new ArrayList<int[]>();
            for (int f = 1; f < width - 1; f++)
                for (int g = 1; g < height - 1; g++) {
                    if (!free(f, g)) continue;
                    any.add(new int[]{f, g});
                    if (away && Math.max(Math.abs(f - heroF), Math.abs(g - heroG)) >= AWAY_DISTANCE)
                        far.add(new int[]{f, g});
                }
            var from = far.isEmpty() ? any : far;
            if (from.isEmpty()) throw new IllegalStateException("No free tile left in the room");
            return from;
        }
    }
}
