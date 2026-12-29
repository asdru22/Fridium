package io.github.asdru22.fridium.level.castle;

/**
 * One of the four straight ways across the grid, in turning order.
 */
enum Heading {
    F_UP(1, 0), G_DOWN(0, -1), F_DOWN(-1, 0), G_UP(0, 1);

    final int df, dg;

    Heading(int df, int dg) {
        this.df = df;
        this.dg = dg;
    }

    /**
     * Whether it goes along f, so its sides are along g.
     */
    boolean alongF() {
        return df != 0;
    }

    Heading turned(int quarters) {
        return values()[Math.floorMod(ordinal() + quarters, 4)];
    }

    Heading opposite() {
        return turned(2);
    }
}
