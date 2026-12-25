package io.github.asdru22.fridium.level.castle;

/**
 * Tile (f, g).
 */
record Tile(int f, int g) {
    Tile step(Heading way, int tiles) {
        return new Tile(f + way.df * tiles, g + way.dg * tiles);
    }

    double distance(Tile other) {
        return Math.hypot(f - other.f, g - other.g);
    }
}
