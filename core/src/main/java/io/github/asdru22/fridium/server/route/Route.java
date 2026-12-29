package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.content.route.AreaNpcs;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.content.route.RouteTuning;
import io.github.asdru22.fridium.content.route.RouteTunings;
import io.github.asdru22.fridium.content.route.ZoneDepth;
import io.github.asdru22.fridium.content.route.Zones;
import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The rooms of one depth and how they connect: the spine room, whose main exit leads one-way to the next depth's, and
 * a few side branches off it, each a short row of rooms with a door back toward the spine in every room, the last also
 * with a shortcut straight back to the spine room; and what each room holds ({@link Contents}). The last depth of a zone
 * ({@link Zones}) has no branches: its spine room is the campfire room, whose main exit leads one-way to the boss's room,
 * and that one's to the next depth. Follows from the game's seed and the depth alone, so the same depth always has the
 * same route. Pure.
 */
public final class Route {
    /**
     * The most side branches any depth's {@link RouteTuning} may give. Door markers are named for exits up front
     * ({@link Exit#names}), so this is fixed for the game, whatever the tuning says.
     */
    public static final int MAX_BRANCHES = 3;
    /**
     * Name of the seed part {@link #of} rolls from, beside each room's own ({@link RoomId#seed}).
     */
    private static final String SEED = "route";
    /**
     * Name of the seed part under a room's own that its {@link #contents} roll from.
     */
    private static final String CONTENTS = "contents";

    private final long seed;
    private final int depth;
    private final RouteTuning tuning;
    /**
     * Where in its zone the depth is.
     */
    private final ZoneDepth zone;
    private final List<Branch> branches;

    private Route(long seed, int depth, RouteTuning tuning, ZoneDepth zone, List<Branch> branches) {
        this.seed = seed;
        this.depth = depth;
        this.tuning = tuning;
        this.zone = zone;
        this.branches = List.copyOf(branches);
    }

    /**
     * The route of {@code depth} (from 1) in the game of {@code seed}.
     */
    public static Route of(long seed, int depth) {
        return of(seed, depth, RouteTunings.of(depth));
    }

    /**
     * As {@link #of(long, int)}, shaped and filled as {@code tuning} says instead of the depth's own.
     */
    static Route of(long seed, int depth, RouteTuning tuning) {
        var zone = Zones.of(seed, depth);
        if (tuning.maxBranches() > MAX_BRANCHES)
            throw new IllegalStateException("tuning of depth " + depth + " over " + MAX_BRANCHES + " branches");
        if (zone.last()) return new Route(seed, depth, tuning, zone, List.of());
        var rng = new SplittableRandom(Seeds.of(seed, SEED, depth));
        int count = rng.nextInt(tuning.minBranches(), tuning.maxBranches() + 1);
        var branches = new ArrayList<Branch>(count);
        for (int number = 1; number <= count; number++)
            branches.add(new Branch(depth, number, rng.nextInt(tuning.minLength(), tuning.maxLength() + 1)));
        return new Route(seed, depth, tuning, zone, branches);
    }

    public int depth() {
        return depth;
    }

    /**
     * Where in its zone the depth is.
     */
    public ZoneDepth zone() {
        return zone;
    }

    /**
     * The spine room: the one the party reaches the depth in.
     */
    public RoomId spine() {
        return RoomId.spine(depth);
    }

    /**
     * The side branches, by number from 1; none in the last depth of a zone.
     */
    public List<Branch> branches() {
        return branches;
    }

    /**
     * Side branch {@code number}, from 1.
     */
    public Branch branch(int number) {
        if (number < 1 || number > branches.size())
            throw new IllegalArgumentException("no branch " + number + " at depth " + depth);
        return branches.get(number - 1);
    }

    /**
     * Every room of the depth: the spine room, the boss's if it has one, then each branch's rooms in order.
     */
    public List<RoomId> rooms() {
        var rooms = new ArrayList<RoomId>();
        rooms.add(spine());
        if (zone.last()) rooms.add(RoomId.boss(depth));
        for (var branch : branches) for (int i = 1; i <= branch.length(); i++) rooms.add(branch.room(i));
        return rooms;
    }

    /**
     * Whether {@code room} is a room of this depth.
     */
    public boolean has(RoomId room) {
        return room.depth() == depth
            && (room.spine() ? !room.boss() || zone.last()
            : room.branch() <= branches.size() && room.index() <= branch(room.branch()).length());
    }

    /**
     * The ways out of {@code room}, each a door: from the spine room the entrance (it does not open: the party arrives
     * there, from the depth before, or the lobby at depth 1), the main exit, then one per branch; from the boss's room
     * the entrance, from the campfire room, and the way onward to the next depth; from a branch room the way back,
     * then on, or from the last room of a longer branch the shortcut. In a branch of one room the way back is the
     * shortcut.
     *
     * @throws IllegalArgumentException if {@code room} is no room of this depth
     */
    public List<Exit> exits(RoomId room) {
        if (!has(room)) throw new IllegalArgumentException("no room " + room + " at depth " + depth);
        var exits = new ArrayList<Exit>();
        if (room.spine()) {
            exits.add(new Exit(Exit.Way.ENTRANCE, before(room)));
            if (room.boss()) exits.add(new Exit(Exit.Way.ONWARD, RoomId.spine(depth + 1)));
            else exits.add(new Exit(Exit.Way.MAIN, zone.last() ? RoomId.boss(depth) : RoomId.spine(depth + 1)));
            for (var branch : branches) exits.add(new Exit(Exit.Way.BRANCH, branch.room(1)));
            return exits;
        }
        var branch = branch(room.branch());
        int i = room.index();
        exits.add(new Exit(Exit.Way.BACK, i == 1 ? spine() : branch.room(i - 1)));
        if (i < branch.length()) exits.add(new Exit(Exit.Way.ON, branch.room(i + 1)));
        else if (i > 1) exits.add(new Exit(Exit.Way.SHORTCUT, spine()));
        return exits;
    }

    /**
     * The room the party comes to {@code room}, one of the spine, from; null for the lobby.
     */
    private RoomId before(RoomId room) {
        if (room.boss()) return spine();
        if (depth == 1) return null;
        // The first depth of a zone comes after the boss of the one before.
        return zone.place() == 1 ? RoomId.boss(depth - 1) : RoomId.spine(depth - 1);
    }

    /**
     * What {@code room} holds, rolled from its own seed: the same on every visit. A big area also holds the NPCs whose
     * turn it is ({@link AreaNpcs}).
     *
     * @throws IllegalArgumentException if {@code room} is no room of this depth
     */
    public Contents contents(RoomId room) {
        if (!has(room)) throw new IllegalArgumentException("no room " + room + " at depth " + depth);
        var kind = RoomKind.of(room, zone);
        var rolled = ContentOdds.roll(kind, tuning, new SplittableRandom(Seeds.of(room.seed(seed), CONTENTS)));
        if (kind != RoomKind.AREA) return rolled;
        var held = new ArrayList<>(rolled.held());
        for (var npc : AreaNpcs.in(zone)) held.add(Content.of(npc));
        return new Contents(held);
    }
}
