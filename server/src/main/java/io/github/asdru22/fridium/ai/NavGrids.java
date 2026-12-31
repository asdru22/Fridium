package io.github.asdru22.fridium.ai;

import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.HashMap;
import java.util.Map;

/**
 * The {@link NavGrid}s of one level: a grid for each size of walker, as a large one does not fit where others do. Nearly
 * all are of one size, so there are seldom more than two.
 */
public final class NavGrids {
    private final Ground level;
    private final Map<Hitbox, NavGrid> grids = new HashMap<>();

    /**
     * Those of {@code level}, which they go on asking: tell them of every tile that changes ({@link #update}).
     */
    public NavGrids(Ground level) {
        this.level = level;
    }

    /**
     * That of walkers of {@code hitbox}, made the first time one is asked for.
     */
    public NavGrid of(Hitbox hitbox) {
        return grids.computeIfAbsent(hitbox, body -> NavGrid.of(level, body));
    }

    /**
     * Tells every grid there is that tile (f, g) of the level changed. One made later reads it as it is then.
     */
    public void update(int f, int g) {
        for (var grid : grids.values()) grid.update(f, g);
    }
}
