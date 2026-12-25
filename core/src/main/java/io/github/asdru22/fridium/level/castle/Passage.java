package io.github.asdru22.fridium.level.castle;

/**
 * A straight passage, {@link #WIDTH} tiles wide, from room {@code from} to room {@code to} of a {@link CastleLayout}.
 *
 * @param area    its floor, between the floors of the two rooms
 * @param heading the way it goes from the first to the second
 */
record Passage(int from, int to, Area area, Heading heading) {
    static final int WIDTH = 3;

    boolean joins(int room) {
        return from == room || to == room;
    }

    boolean joins(int a, int b) {
        return joins(a) && joins(b);
    }

    /**
     * The tile of {@code room} in front of the middle of the passage.
     */
    Tile mouth(int room) {
        var out = room == to ? heading : heading.opposite();
        return area.edge(out, area.firstLine(out) + WIDTH / 2).step(out, 1);
    }
}
