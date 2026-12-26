package io.github.asdru22.fridium.level.castle;

import io.github.asdru22.fridium.level.area.Spot;

/**
 * Tile (f, g).
 */
record Tile(int f, int g) {
    Tile step(Heading way, int tiles) {
        return new Tile(f + way.df * tiles, g + way.dg * tiles);
    }

    static Tile of(Spot spot) {
        return new Tile(spot.f(), spot.g());
    }

    Spot spot() {
        return new Spot(f, g);
    }

    double distance(Tile other) {
        return Math.hypot(f - other.f, g - other.g);
    }
}
