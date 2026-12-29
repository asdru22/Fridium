package io.github.asdru22.fridium.level.area;

/**
 * Tile (f, g) of a level, where something stands.
 */
public record Spot(int f, int g) {
    double distance(Spot other) {
        return Math.hypot(f - other.f, g - other.g);
    }
}
