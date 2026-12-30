package io.github.asdru22.fridium.content.blocks;

/**
 * An edge of a tile's top, by the letter that names it in a {@link BlockState}, as drawn in the unturned view: n upper
 * right, e lower right, s lower left, w upper left. Several of them are one number, a {@link #bit} each.
 */
public enum Edge {
    N(1, 0), E(0, -1), S(-1, 0), W(0, 1);

    /**
     * How many there are.
     */
    public static final int COUNT = 4;

    /**
     * Offset to the tile across this edge.
     */
    public final int df, dg;

    Edge(int df, int dg) {
        this.df = df;
        this.dg = dg;
    }

    /**
     * This edge alone, in a number holding several.
     */
    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int edges) {
        return (edges & bit()) != 0;
    }

    /**
     * The edge of the tile across this one that touches it.
     */
    public Edge opposite() {
        return values()[(ordinal() + COUNT / 2) % COUNT];
    }

    /**
     * {@code edges} as drawn once the view turns one quarter turn counterclockwise: n as w, e as n, s as e, w as s.
     */
    static int turned(int edges) {
        return edges >> 1 | (edges & 1) << COUNT - 1;
    }
}
