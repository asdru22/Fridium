package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.content.terrain.CastleDef;
import io.github.asdru22.fridium.content.terrain.Span;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

/**
 * Where a castle's rooms and passages are. The way is a chain of rooms, each beyond a passage off the one before: it
 * goes ahead or to a side, never back, and turns at the latest after {@link #STRAIGHT} rooms in a line. Side rooms then
 * hang off its halls, or off each other, and some get a second passage to a room near on the way, a loop around part
 * of it that never skips much. Nothing touches: at least two tiles of barrier are between floors no passage joins.
 */
final class CastleLayout {
    /**
     * Tiles of floor across the first room.
     */
    private static final int START_SIZE = 7;
    /**
     * Most rooms in a row the way goes on in a straight line.
     */
    private static final int STRAIGHT = 2;
    /**
     * Rooms further on the way that a loop may lead to, at most.
     */
    private static final int LOOP_SKIP = 2;
    /**
     * Tiles of the longest loop passage.
     */
    private static final int LOOP_LENGTH = 9;
    /**
     * Tiles between floors that are not joined, at least.
     */
    private static final int APART = 2;
    /**
     * Rolls for a place for one room before the layout is given up, and layouts before the castle is.
     */
    private static final int ROOM_TRIES = 40, TRIES = 1000;

    /**
     * The rooms of the way in order, then the side rooms.
     */
    final List<Room> rooms = new ArrayList<>();
    /**
     * The passages of the way in order, then one to each side room, in order, then the loops.
     */
    final List<Passage> passages = new ArrayList<>();
    /**
     * How many of {@link #rooms} are on the way.
     */
    private int way;
    private final CastleDef castle;
    /**
     * Side rooms that must lead nowhere else, at least.
     */
    private final int fewestDeadEnds;
    private final SplittableRandom rng;

    private CastleLayout(CastleDef castle, int fewestDeadEnds, SplittableRandom rng) {
        this.castle = castle;
        this.fewestDeadEnds = fewestDeadEnds;
        this.rng = rng;
    }

    /**
     * A layout of {@code castle}, its lowest edge on f = 0 and g = 0.
     *
     * @param deadEnds side rooms that lead nowhere else, at least
     * @throws IllegalStateException if the castle's rooms do not fit around each other
     */
    static CastleLayout roll(CastleDef castle, int deadEnds, SplittableRandom rng) {
        for (int i = 0; i < TRIES; i++) {
            var layout = new CastleLayout(castle, deadEnds, rng);
            if (!layout.growWay() || !layout.growSides() || layout.deadEnds().size() < deadEnds) continue;
            layout.growLoops();
            layout.settle();
            return layout;
        }
        throw new IllegalStateException("No room for castle " + castle.id());
    }

    int start() {
        return 0;
    }

    int end() {
        return way - 1;
    }

    /**
     * How many rooms the way has, the first and the last included.
     */
    int way() {
        return way;
    }

    List<Passage> passagesOf(int room) {
        return passages.stream().filter(p -> p.joins(room)).toList();
    }

    /**
     * The side rooms that lead nowhere else.
     */
    List<Integer> deadEnds() {
        return IntStream.range(way, rooms.size()).filter(this::deadEnd).boxed().toList();
    }

    private boolean deadEnd(int room) {
        return room >= way && passagesOf(room).size() == 1;
    }

    private boolean growWay() {
        int halls = castle.halls().roll(rng);
        var ahead = Heading.values()[rng.nextInt(4)];
        rooms.add(new Room(Area.ahead(new Tile(0, 0), ahead, START_SIZE, START_SIZE, 0), ahead, 0));
        var last = ahead;
        int straight = 0;
        for (int i = 1; i <= halls + 1; i++) {
            boolean end = i == halls + 1;
            Heading next = null;
            for (int t = 0; t < ROOM_TRIES && next == null; t++) {
                var heading = ahead.turned(rng.nextInt(-1, 2));
                if (heading == last.opposite() || heading == last && straight == STRAIGHT) continue;
                if (grow(i - 1, heading, end ? castle.end() : castle.hallLength(), end ? castle.end() : castle.hallWidth(), i))
                    next = heading;
            }
            if (next == null) return false;
            straight = next == last ? straight + 1 : 1;
            last = next;
        }
        way = rooms.size();
        return true;
    }

    private boolean growSides() {
        int sides = castle.sides().roll(rng);
        for (int i = 0; i < sides; i++) {
            boolean grown = false;
            for (int t = 0; t < ROOM_TRIES && !grown; t++) {
                boolean deeper = rooms.size() > way && rng.nextDouble() < castle.deeper();
                int host = deeper ? rng.nextInt(way, rooms.size()) : rng.nextInt(1, end());
                grown = grow(host, Heading.values()[rng.nextInt(4)], castle.sideSize(), castle.sideSize(), rooms.get(host).at());
            }
            if (!grown) return false;
        }
        return true;
    }

    /**
     * Adds a room beyond a new passage going {@code heading} from room {@code host}, if there is space for the ones
     * rolled.
     */
    private boolean grow(int host, Heading heading, Span lengths, Span widths, int at) {
        var from = rooms.get(host).area();
        int line = rng.nextInt(from.firstLine(heading) + 1, from.lastLine(heading));
        int gap = castle.passage().roll(rng), length = lengths.roll(rng), width = widths.roll(rng);
        var mouth = from.edge(heading, line);
        var passage = Area.ahead(mouth.step(heading, 1), heading, gap, Passage.WIDTH, Passage.WIDTH / 2);
        var area = Area.ahead(mouth.step(heading, gap + 1), heading, length, width, rng.nextInt(1, width - 1));
        if (!free(passage, host, -1) || !free(area, host, -1)) return false;
        passages.add(new Passage(host, rooms.size(), passage, heading));
        rooms.add(new Room(area, heading, at));
        return true;
    }

    private void growLoops() {
        var pairs = new ArrayList<int[]>();
        for (int side = way; side < rooms.size(); side++)
            for (int other = 1; other < side; other++)
                if (other != end() && Math.abs(rooms.get(side).at() - rooms.get(other).at()) <= LOOP_SKIP)
                    pairs.add(new int[]{side, other});
        Collections.shuffle(pairs, Random.from(rng));
        int loops = 0;
        for (var pair : pairs) {
            if (loops == castle.loops()) return;
            int opened = (deadEnd(pair[0]) ? 1 : 0) + (deadEnd(pair[1]) ? 1 : 0);
            if (deadEnds().size() - opened < fewestDeadEnds) continue;
            if (join(pair[0], pair[1])) loops++;
        }
    }

    /**
     * Adds a straight passage between rooms {@code a} and {@code b}, if they face each other, near enough, with nothing
     * in between and no passage yet.
     */
    private boolean join(int a, int b) {
        if (passages.stream().anyMatch(p -> p.joins(a, b))) return false;
        Area from = rooms.get(a).area(), to = rooms.get(b).area();
        for (var heading : Heading.values()) {
            int first = Math.max(from.firstLine(heading), to.firstLine(heading)) + 1;
            int last = Math.min(from.lastLine(heading), to.lastLine(heading)) - 1;
            if (first > last) continue;
            int line = rng.nextInt(first, last + 1);
            Tile near = from.edge(heading, line), far = to.edge(heading.opposite(), line);
            int gap = (far.f() - near.f()) * heading.df + (far.g() - near.g()) * heading.dg - 1;
            if (gap < APART || gap > LOOP_LENGTH) continue;
            var area = Area.ahead(near.step(heading, 1), heading, gap, Passage.WIDTH, Passage.WIDTH / 2);
            if (!free(area, a, b)) continue;
            passages.add(new Passage(a, b, area, heading));
            return true;
        }
        return false;
    }

    /**
     * Whether {@code area} is {@link #APART} from every passage and every room but {@code a} and {@code b}.
     */
    private boolean free(Area area, int a, int b) {
        var around = area.grown(APART);
        for (int i = 0; i < rooms.size(); i++)
            if (i != a && i != b && around.overlaps(rooms.get(i).area())) return false;
        return passages.stream().noneMatch(p -> around.overlaps(p.area()));
    }

    /**
     * Moves everything so the lowest floor is on 1, beside its barrier on 0.
     */
    private void settle() {
        int df = 1 - rooms.stream().mapToInt(r -> r.area().f0()).min().orElseThrow();
        int dg = 1 - rooms.stream().mapToInt(r -> r.area().g0()).min().orElseThrow();
        rooms.replaceAll(r -> new Room(r.area().moved(df, dg), r.heading(), r.at()));
        passages.replaceAll(p -> new Passage(p.from(), p.to(), p.area().moved(df, dg), p.heading()));
    }
}
