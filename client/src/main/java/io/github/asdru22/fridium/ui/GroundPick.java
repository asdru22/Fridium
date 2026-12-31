package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Ground;

/**
 * Client side: the point of the world the player means by a point on screen: that of the block surface drawn there, on
 * the top of a block or on its side. A point on a side is a hair in front of it, on the tile before the block. A block to
 * be struck, such as a vase, gives its middle wherever it is pointed at, as a creature does, so shots do not go by it. It
 * looks past trees and what nobody ever stands on ({@link Level#aimedTopAt}), such as pillars, to what is behind them.
 */
public final class GroundPick {
    /**
     * Height between the samples along the line of sight, in blocks.
     */
    private static final float STEP = 1 / 32f;
    /**
     * How far inside the edge of its tile a point on top of a block is kept, in tiles.
     */
    private static final float MARGIN = 0.01f;

    private final Level level;
    private final IsoView view;
    private final Vector2 spot = new Vector2();
    private final Vector2 before = new Vector2();

    public GroundPick(Level level, IsoView view) {
        this.level = level;
        this.view = view;
    }

    /**
     * Puts into {@code out} the point meant by screen point (x, y), in game pixels of the world. Falls back to the floor
     * where no block is drawn there.
     */
    public void at(float x, float y, Vector3 out) {
        // Follows the line of sight from the highest top down, so the first block it enters is the one seen.
        float highest = Level.FLOOR_H + level.maxBlocks();
        view.screenToWorld(x, y, highest + STEP, before);
        for (float h = highest; h >= 0; h -= STEP) {
            view.screenToWorld(x, y, h, spot);
            int f = Ground.tile(spot.x), g = Ground.tile(spot.y);
            float middle = level.strikableMiddle(spot.x, spot.y, h);
            if (!Float.isNaN(middle)) {
                out.set(f, g, middle);
                return;
            }
            float top = level.aimedTopAt(spot.x, spot.y, h);
            if (!Float.isNaN(top)) {
                boolean side = top - h > STEP && (f != Ground.tile(before.x) || g != Ground.tile(before.y));
                if (side) {
                    out.set(before.x, before.y, h + STEP);
                } else {
                    // Where the line meets the top itself, which may be a hair before the tile.
                    view.screenToWorld(x, y, top, spot);
                    out.set(inside(spot.x, f), inside(spot.y, g), top);
                }
                return;
            }
            before.set(spot);
        }
        view.screenToWorld(x, y, Level.FLOOR_H, spot);
        out.set(spot.x, spot.y, Level.FLOOR_H);
    }

    private static float inside(float at, int tile) {
        return Math.clamp(at, tile - 0.5f + MARGIN, tile + 0.5f - MARGIN);
    }
}
