package io.github.asdru22.fridium.content.route;

/**
 * Relative chance of each kind of room contents: nothing, a fight, loot, or both. Each weight is at least 1, so every
 * kind can come up; the weights need not add up to anything in particular, as with {@code Weighted}.
 */
public record RoomOdds(int none, int fight, int loot, int both) {
    public RoomOdds {
        if (none < 1 || fight < 1 || loot < 1 || both < 1)
            throw new IllegalArgumentException("every weight must be at least 1: " + this);
    }
}
