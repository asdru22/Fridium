package io.github.asdru22.fridium.level.terrain;

import io.github.asdru22.fridium.content.terrain.AreaSize;
import io.github.asdru22.fridium.content.terrain.Span;
import io.github.asdru22.fridium.level.area.Camp;
import io.github.asdru22.fridium.level.area.DoorSpot;
import io.github.asdru22.fridium.level.area.Muster;
import io.github.asdru22.fridium.level.area.Spot;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;

/**
 * Picks where everything of a big area on open land is: the entrance at one end of the strip and the exit at the other,
 * each leaning on a piece of wall of its own, the exit's guards before it, doors into side rooms and chests, each deep in
 * a pocket of its own, and camps, most of them spread along the way and the others in pockets. What must be there comes
 * first; camps come last, as many as there is room for, and share the area's mobs.
 */
final class AreaStep {
    /**
     * Tiles from the outermost place for a door at an end of the strip to the entrance or the exit, at most.
     */
    private static final int EDGE = 6;
    /**
     * King moves around a door that are land, level and free of obstacles: its wall, and a way around that.
     */
    private static final int DOOR_CLEAR = 2;
    /**
     * King moves around a camp, a chest and an NPC that stay free of obstacles.
     */
    private static final int CLEAR = 1;
    /**
     * Tiles from the exit to the middle of its guards' camp, at least, about, and at most.
     */
    private static final double GUARD_MIN = 4, GUARD_AT = 5, GUARD_MAX = 7;
    /**
     * Tiles between the middles of two camps, at least: past the furthest chase, so camps are fought one at a time.
     */
    private static final double CAMPS_APART = 13;
    /**
     * Tiles from a camp to the entrance, to the exit, so its guards are the nearest to it, and to another door.
     */
    private static final double CAMP_FROM_ENTRANCE = 12, CAMP_FROM_EXIT = 15, CAMP_FROM_SIDE = 7;
    /**
     * Tiles from a side door to other doors and to the guards, and from a chest to other chests, to anything else, and to
     * a camp, at least, while there is room.
     */
    private static final double SIDE_FROM_DOOR = 16, SIDE_FROM_GUARDS = 14, CHESTS_APART = 14, CHEST_APART = 6,
        CHEST_FROM_CAMP = 5;
    /**
     * Tiles from the place furthest into a pocket to a chest or a door in it, at most.
     */
    private static final double DEEP = 2;
    /**
     * Tiles from the strip's middle line to a camp on the way, at most: near enough to notice whoever walks by.
     */
    private static final double ON_WAY = 6;
    /**
     * Share of the camps, the guards' left out, that are in pockets.
     */
    private static final double IN_POCKETS = 1 / 3.0;
    /**
     * Tiles between an NPC and the way, at most, and from it to the nearest camp, out of its sight, and to any door,
     * chest or other NPC, at least, while there is room.
     */
    private static final int NPC_ASIDE = 2;
    private static final double NPC_FROM_CAMP = 10, NPC_APART = 6;
    /**
     * What distances shrink to at each try to place what must be there, and how often.
     */
    private static final double SHRINK = 0.9;
    private static final int SHRINKS = 10;
    /**
     * Mobs that guard the exit, and in another camp, about.
     */
    private static final Span GUARDS = new Span(4, 5);
    private static final int CAMP_MOBS = 3;
    /**
     * Fewest and most mobs of a camp, while every camp there is room for is there.
     */
    private static final int CAMP_MIN = 2, CAMP_MAX = 4;

    private final TerrainPlan plan;
    private final Muster muster;
    private final SplittableRandom rng;
    /**
     * Pockets with a door or a chest.
     */
    private final Set<Integer> held = new HashSet<>();
    /**
     * Tiles with the land doors need around them, and with what camps need, in the order they are tried.
     */
    private final List<Integer> doorTiles, tiles;
    final DoorSpot entrance, exit;
    final List<DoorSpot> sides = new ArrayList<>();
    final List<Camp.Mob> mobs = new ArrayList<>();
    private final int guards;
    /**
     * The middle of every camp but the guards', first those on the way.
     */
    final List<Integer> camps = new ArrayList<>();
    private final List<Integer> chests = new ArrayList<>();

    /**
     * @throws IllegalStateException if the land has no room for the doors or the chests
     */
    AreaStep(Strip strip, int sides, Span mobs, Muster muster, SplittableRandom rng) {
        plan = strip.plan();
        this.muster = muster;
        this.rng = rng;
        doorTiles = around(DOOR_CLEAR);
        tiles = around(CLEAR);
        entrance = put(edge(strip.first(), tile -> true), strip.first().way());
        var end = strip.last();
        exit = put(edge(end, tile -> guards(tile, end) >= 0), end.way());
        guards = guards(index(exit.at()), end);
        plan.keepClear(guards, CLEAR);
        for (int i = 0; i < sides; i++) side();
        for (int i = 0; i < AreaSize.CHESTS; i++) chest();
        pitch(mobs.roll(rng));
    }

    /**
     * What paths lead to beside the exit.
     */
    List<Integer> sites() {
        var sites = new ArrayList<>(camps);
        sites.add(guards);
        for (var side : sides) sites.add(index(side.at()));
        sites.addAll(chests);
        return sites;
    }

    List<Spot> chests() {
        return chests.stream().map(this::spot).toList();
    }

    int index(Spot spot) {
        return plan.index(spot.f(), spot.g());
    }

    private Spot spot(int tile) {
        return new Spot(plan.f(tile), plan.g(tile));
    }

    /**
     * The tiles with land up to {@code reach} king moves around, shuffled.
     */
    private List<Integer> around(int reach) {
        var found = new ArrayList<Integer>();
        for (int i = 0; i < plan.size(); i++) if (plan.landAround(i, reach)) found.add(i);
        Collections.shuffle(found, Random.from(rng));
        return found;
    }

    /**
     * A tile for a door by the edge of the land at {@code end} of the strip, that is {@code fit}.
     */
    private int edge(Strip.End end, IntPredicate fit) {
        var there = doorTiles.stream().filter(tile -> plan.pocket[tile] == 0 && plan.along[tile] == end.along()).toList();
        double last = there.stream().mapToDouble(tile -> end.beyond(plan, tile)).max().orElse(0);
        return there.stream().filter(tile -> end.beyond(plan, tile) > last - EDGE && fit.test(tile)).findFirst()
            .orElseThrow(() -> new IllegalStateException("No place for a door by the edge"));
    }

    /**
     * Puts a door on {@code tile} and the wall it leans on behind it. By an edge in direction {@code way} of
     * {@link TerrainPlan#DF} it never has the wall between itself and the land.
     */
    private DoorSpot put(int tile, int way) {
        // By the edge up f or down g the wall is toward +f: behind the door, or along the edge.
        var door = new DoorSpot(spot(tile), way == 0 || way == 1 ? DoorSpot.SIDE : DoorSpot.BACK);
        for (var behind : door.wall()) plan.wall[index(behind)] = true;
        plan.keepClear(tile, DOOR_CLEAR);
        plan.flatten(tile, DOOR_CLEAR);
        return door;
    }

    /**
     * The middle of the camp that guards a door on {@code tile} at {@code end} of the strip: before it, toward the rest
     * of the land; -1 if there is no room.
     */
    private int guards(int tile, Strip.End end) {
        // The front of a door looks down f or down g, whichever is away from its wall.
        boolean side = end.way() == 0 || end.way() == 1;
        double df = (side ? -1 : 0) - Math.cos(end.out()), dg = (side ? 0 : -1) - Math.sin(end.out());
        double length = Math.hypot(df, dg);
        double f = plan.f(tile) + df / length * GUARD_AT, g = plan.g(tile) + dg / length * GUARD_AT;
        int best = -1;
        double nearest = Double.POSITIVE_INFINITY;
        for (int other : tiles) {
            double apart = plan.distance(tile, other), off = Math.hypot(plan.f(other) - f, plan.g(other) - g);
            if (plan.pocket[other] != 0 || apart < GUARD_MIN || apart > GUARD_MAX || off >= nearest) continue;
            nearest = off;
            best = other;
        }
        return best;
    }

    private void side() {
        int tile = pick(deep(doorTiles), (at, near) -> doorsApart(at, SIDE_FROM_DOOR * near)
            && plan.distance(at, guards) >= SIDE_FROM_GUARDS * near);
        sides.add(put(tile, rng.nextInt(4)));
        held.add(plan.pocket[tile]);
    }

    /**
     * Those of {@code from} that are deep in a pocket that holds nothing yet.
     */
    private List<Integer> deep(List<Integer> from) {
        var deepest = new HashMap<Integer, Double>();
        for (int tile : from) deepest.merge(plan.pocket[tile], plan.off[tile], Math::max);
        return from.stream().filter(tile -> plan.pocket[tile] != 0 && !held.contains(plan.pocket[tile])
            && plan.off[tile] >= deepest.get(plan.pocket[tile]) - DEEP).toList();
    }

    private boolean doorsApart(int tile, double apart) {
        return plan.distance(tile, index(entrance.at())) >= apart && plan.distance(tile, index(exit.at())) >= apart
            && sides.stream().allMatch(side -> plan.distance(tile, index(side.at())) >= apart);
    }

    private boolean apart(int tile, List<Integer> others, double apart) {
        for (int other : others) if (plan.distance(tile, other) < apart) return false;
        return true;
    }

    /**
     * Pitches the camps of {@code count} mobs in all: the guards', then as many others as there is room for, of about
     * {@link #CAMP_MOBS} each, who share the rest.
     */
    private void pitch(int count) {
        int guarding = GUARDS.roll(rng), left = count - guarding;
        int wanted = Math.max(1, Math.round(left / (float) CAMP_MOBS));
        pitchOnWay(wanted - (int) Math.round(wanted * IN_POCKETS));
        // Fewer of them too where the way had no room for all of its own.
        pitchInPockets((int) Math.round(camps.size() * IN_POCKETS / (1 - IN_POCKETS)));
        if (camps.isEmpty()) throw new IllegalStateException("No room for a camp");
        var sizes = new int[camps.size()];
        Arrays.fill(sizes, Math.min(CAMP_MIN, left / sizes.length));
        for (int more = left - IntStream.of(sizes).sum(); more > 0; more--) {
            // Past the most only if every camp is that big.
            int most = Math.max(CAMP_MAX, IntStream.of(sizes).min().orElseThrow() + 1);
            var small = IntStream.range(0, sizes.length).filter(i -> sizes[i] < most).toArray();
            sizes[small[rng.nextInt(small.length)]]++;
        }
        camp(guards, guarding);
        for (int i = 0; i < sizes.length; i++) camp(camps.get(i), sizes[i]);
    }

    /**
     * Pitches up to {@code count} camps by the strip's middle line, from the entrance to the exit, as evenly as there is
     * room.
     */
    private void pitchOnWay(int count) {
        var free = tiles.stream().filter(tile -> plan.pocket[tile] == 0 && plan.off[tile] <= ON_WAY && campFits(tile)).toList();
        double first = free.stream().mapToDouble(tile -> plan.along[tile]).min().orElse(0);
        double last = free.stream().mapToDouble(tile -> plan.along[tile]).max().orElse(0);
        for (int i = 0; i < count; i++) {
            double at = count == 1 ? (first + last) / 2 : first + (last - first) * i / (count - 1);
            // Of those about as near, the first as shuffled, so camps are on either side of the way.
            free.stream().filter(this::campFits)
                .min(Comparator.comparingLong(tile -> Math.round(Math.abs(plan.along[tile] - at) / 2)))
                .ifPresent(this::pitchOn);
        }
    }

    /**
     * Pitches up to {@code count} camps in pockets, one in each.
     */
    private void pitchInPockets(int count) {
        var used = new HashSet<Integer>();
        for (int tile : tiles) {
            if (used.size() == count) return;
            if (plan.pocket[tile] == 0 || used.contains(plan.pocket[tile]) || !campFits(tile)) continue;
            pitchOn(tile);
            used.add(plan.pocket[tile]);
        }
    }

    private void pitchOn(int tile) {
        camps.add(tile);
        plan.keepClear(tile, CLEAR);
    }

    /**
     * Whether a camp on {@code tile} is far enough from everything there is already.
     */
    private boolean campFits(int tile) {
        return plan.distance(tile, guards) >= CAMPS_APART && apart(tile, camps, CAMPS_APART)
            && apart(tile, chests, CHEST_FROM_CAMP)
            && plan.distance(tile, index(entrance.at())) >= CAMP_FROM_ENTRANCE
            && plan.distance(tile, index(exit.at())) >= CAMP_FROM_EXIT
            && sides.stream().allMatch(side -> plan.distance(tile, index(side.at())) >= CAMP_FROM_SIDE);
    }

    private void camp(int middle, int count) {
        var free = new ArrayList<Spot>();
        for (int df = -1; df <= 1; df++)
            for (int dg = -1; dg <= 1; dg++) free.add(new Spot(plan.f(middle) + df, plan.g(middle) + dg));
        mobs.addAll(Camp.set(muster.groups(count, rng), free, rng));
    }

    private void chest() {
        int tile = pick(deep(tiles), (at, near) -> !plan.clear[at] && apart(at, chests, CHESTS_APART * near)
            && plan.distance(at, guards) >= CHEST_APART * near && doorsApart(at, CHEST_APART * near));
        chests.add(tile);
        held.add(plan.pocket[tile]);
        plan.keepClear(tile, CLEAR);
    }

    /**
     * Picks tiles for {@code count} NPCs to stand beside the way ({@code way} tiles), about halfway along it, once every
     * path is laid, and keeps them free.
     */
    List<Spot> npcs(boolean[] way, int count) {
        var npcs = new ArrayList<Integer>();
        for (int i = 0; i < count; i++) npcs.add(npc(way, npcs));
        return npcs.stream().map(this::spot).toList();
    }

    private int npc(boolean[] way, List<Integer> others) {
        int from = index(entrance.at()), to = index(exit.at());
        int tile = pick(tiles, (at, near) -> plan.path[at] == 0 && !plan.clear[at] && !link(at, way).isEmpty()
            && apart(at, camps, NPC_FROM_CAMP * near) && plan.distance(at, guards) >= NPC_FROM_CAMP * near
            && apart(at, chests, NPC_APART * near) && doorsApart(at, NPC_APART * near)
            && apart(at, others, NPC_APART * near)
            // Halfway: about as far from the entrance as from the exit.
            && Math.abs(plan.distance(at, from) - plan.distance(at, to)) * near <= plan.distance(from, to) / 3);
        plan.keepClear(tile, CLEAR);
        plan.flatten(tile, CLEAR);
        for (int step : link(tile, way)) {
            plan.keepClear(step, 0);
            plan.flatten(step, 0);
        }
        return tile;
    }

    /**
     * The tiles straight from {@code tile} to the nearest of the {@code way}, without either, if there are 1 to
     * {@link #NPC_ASIDE} of them, all open ground; else none.
     */
    private List<Integer> link(int tile, boolean[] way) {
        for (int d = 0; d < 4; d++) {
            var link = new ArrayList<Integer>();
            int at = plan.neighbor(tile, d);
            while (at >= 0 && !plan.wall[at] && !way[at] && link.size() < NPC_ASIDE) {
                link.add(at);
                at = plan.neighbor(at, d);
            }
            if (at >= 0 && way[at] && !link.isEmpty()) return link;
        }
        return List.of();
    }

    /**
     * The first of {@code from} that is {@code fit}, asked for smaller and smaller distances until one is.
     */
    private static int pick(List<Integer> from, Fit fit) {
        double near = 1;
        for (int i = 0; i <= SHRINKS; i++, near *= SHRINK)
            for (int tile : from) if (fit.test(tile, near)) return tile;
        throw new IllegalStateException("No room for everything on the land");
    }

    /**
     * Whether a tile will do, with distances {@code near} times what they should be.
     */
    private interface Fit {
        boolean test(int tile, double near);
    }
}
