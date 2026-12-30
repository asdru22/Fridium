package io.github.asdru22.fridium.level.castle;

import java.util.ArrayList;
import java.util.List;

/**
 * A rectangle of tiles, from (f0, g0) to (f1, g1), both included. Its line {@code n} for a {@link Heading} is the row of
 * tiles going that way at n on the other axis.
 */
record Area(int f0, int g0, int f1, int g1) {
    /**
     * The area {@code length} tiles long and {@code width} wide going {@code way} from {@code start}, one of its first
     * tiles, with {@code before} lines lower than the one of {@code start}.
     */
    static Area ahead(Tile start, Heading way, int length, int width, int before) {
        var last = start.step(way, length - 1);
        int f0 = Math.min(start.f(), last.f()), g0 = Math.min(start.g(), last.g());
        return way.alongF() ? new Area(f0, g0 - before, f0 + length - 1, g0 - before + width - 1)
            : new Area(f0 - before, g0, f0 - before + width - 1, g0 + length - 1);
    }

    int firstLine(Heading way) {
        return way.alongF() ? g0 : f0;
    }

    int lastLine(Heading way) {
        return way.alongF() ? g1 : f1;
    }

    /**
     * The last tile of line {@code line} going {@code way}.
     */
    Tile edge(Heading way, int line) {
        return switch (way) {
            case F_UP -> new Tile(f1, line);
            case F_DOWN -> new Tile(f0, line);
            case G_UP -> new Tile(line, g1);
            case G_DOWN -> new Tile(line, g0);
        };
    }

    Tile middle() {
        return new Tile((f0 + f1) / 2, (g0 + g1) / 2);
    }

    boolean contains(Tile tile) {
        return tile.f() >= f0 && tile.f() <= f1 && tile.g() >= g0 && tile.g() <= g1;
    }

    /**
     * This area with {@code tiles} more on every side, or fewer for a negative number.
     */
    Area grown(int tiles) {
        return new Area(f0 - tiles, g0 - tiles, f1 + tiles, g1 + tiles);
    }

    /**
     * Every tile of it, in a list of its own.
     */
    List<Tile> tiles() {
        var tiles = new ArrayList<Tile>();
        for (int f = f0; f <= f1; f++) for (int g = g0; g <= g1; g++) tiles.add(new Tile(f, g));
        return tiles;
    }

    boolean overlaps(Area other) {
        return f0 <= other.f1 && other.f0 <= f1 && g0 <= other.g1 && other.g0 <= g1;
    }

    Area moved(int df, int dg) {
        return new Area(f0 + df, g0 + dg, f1 + df, g1 + dg);
    }
}
