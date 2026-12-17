package io.github.asdru22.fridium.server.route;

import io.github.asdru22.fridium.random.Seeds;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * The rooms of one depth and how they connect: the spine room, whose main exit leads one-way to the next depth's, and
 * a few side branches off it, each a short row of rooms with a door back toward the spine in every room, the last also
 * with a shortcut straight back to the spine room; and what each room holds ({@link Contents}). Follows from the
 * game's seed and the depth alone, so the same depth always has the same route. Pure.
 */
public final class Route {
    /**
     * Side branches of a depth, at least and at most. Plan step 10 moves these to content data, by depth.
     */
    public static final int MIN_BRANCHES = 1, MAX_BRANCHES = 3;
    /**
     * Rooms of a side branch, at least and at most.
     */
    public static final int MIN_LENGTH = 1, MAX_LENGTH = 3;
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
    private final List<Branch> branches;

    private Route(long seed, int depth, List<Branch> branches) {
        this.seed = seed;
        this.depth = depth;
        this.branches = List.copyOf(branches);
    }

    /**
     * The route of {@code depth} (from 1) in the game of {@code seed}.
     */
    public static Route of(long seed, int depth) {
        RoomId.spine(depth);
        var rng = new SplittableRandom(Seeds.of(seed, SEED, depth));
        int count = rng.nextInt(MIN_BRANCHES, MAX_BRANCHES + 1);
        var branches = new ArrayList<Branch>(count);
        for (int number = 1; number <= count; number++)
            branches.add(new Branch(depth, number, rng.nextInt(MIN_LENGTH, MAX_LENGTH + 1)));
        return new Route(seed, depth, branches);
    }

    public int depth() {
        return depth;
    }

    /**
     * The spine room.
     */
    public RoomId spine() {
        return RoomId.spine(depth);
    }

    /**
     * The side branches, by number from 1.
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
     * Every room of the depth: the spine room, then each branch's rooms in order.
     */
    public List<RoomId> rooms() {
        var rooms = new ArrayList<RoomId>();
        rooms.add(spine());
        for (var branch : branches) for (int i = 1; i <= branch.length(); i++) rooms.add(branch.room(i));
        return rooms;
    }

    /**
     * Whether {@code room} is a room of this depth.
     */
    public boolean has(RoomId room) {
        return room.depth() == depth
            && (room.spine() || room.branch() <= branches.size() && room.index() <= branch(room.branch()).length());
    }

    /**
     * The ways out of {@code room}, each a door: from the spine room the main exit then one per branch; from a branch
     * room the way back, then on, or from the last room of a longer branch the shortcut. In a branch of one room the
     * way back is the shortcut.
     *
     * @throws IllegalArgumentException if {@code room} is no room of this depth
     */
    public List<Exit> exits(RoomId room) {
        if (!has(room)) throw new IllegalArgumentException("no room " + room + " at depth " + depth);
        var exits = new ArrayList<Exit>();
        if (room.spine()) {
            exits.add(new Exit(Exit.Way.MAIN, RoomId.spine(depth + 1)));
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
     * What {@code room} holds, rolled from its own seed: the same on every visit.
     *
     * @throws IllegalArgumentException if {@code room} is no room of this depth
     */
    public Contents contents(RoomId room) {
        if (!has(room)) throw new IllegalArgumentException("no room " + room + " at depth " + depth);
        return ContentOdds.roll(room, new SplittableRandom(Seeds.of(room.seed(seed), CONTENTS)));
    }
}
