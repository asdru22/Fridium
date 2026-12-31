package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Hitbox;

/**
 * Client side: the floor spot the player means by a point on screen, from the block surface drawn there. The top of a
 * block gives the spot under the point. The side of one gives the spot at its foot, so shots fly into the side instead
 * of climbing over to whatever floor the block hides. A block to be struck, such as a vase, gives the middle of its tile
 * wherever it is pointed at, as a creature does, so shots do not go by it. It looks past trees and what nobody ever stands on
 * ({@link Level#aimedTopAt}), such as pillars, to what is behind them.
 */
public final class GroundPick {
    /**
     * Height between the samples along the line of sight, in blocks.
     */
    private static final float STEP = 1 / 32f;
    /**
     * How far past a footprint's reach a spot is kept from higher tiles, in tiles.
     */
    private static final float MARGIN = 0.01f;

    private final Level level;
    private final IsoView view;
    private final Vector2 before = new Vector2();

    public GroundPick(Level level, IsoView view) {
        this.level = level;
        this.view = view;
    }

    /**
     * Puts into {@code out} the spot meant by screen point (x, y), in game pixels of the world. Falls back to the floor
     * where no block is drawn there.
     */
    public void at(float x, float y, Vector2 out) {
        // Follows the line of sight from the highest top down, so the first block it enters is the one seen.
        float highest = Level.FLOOR_H + level.maxBlocks();
        view.screenToWorld(x, y, highest + STEP, before);
        for (float h = highest; h >= 0; h -= STEP) {
            view.screenToWorld(x, y, h, out);
            if (level.strikableAt(out.x, out.y, h)) {
                out.set(Ground.tile(out.x), Ground.tile(out.y));
                return;
            }
            float top = level.aimedTopAt(out.x, out.y, h);
            if (!Float.isNaN(top)) {
                int f = Ground.tile(before.x), g = Ground.tile(before.y);
                boolean side = top - h > STEP && (f != Ground.tile(out.x) || g != Ground.tile(out.y));
                if (side) {
                    // Back onto the tile in front of the face.
                    out.set(Math.max(f - 0.5f + MARGIN, Math.min(f + 0.5f - MARGIN, out.x)),
                        Math.max(g - 0.5f + MARGIN, Math.min(g + 0.5f - MARGIN, out.y)));
                    keepClear(out, level.top(f, g));
                } else {
                    keepClear(out, top);
                }
                return;
            }
            before.set(out);
        }
        view.screenToWorld(x, y, Level.FLOOR_H, out);
    }

    /**
     * Moves {@code spot}, on ground at height {@code h}, away from higher tiles beside it. Shots read the height of a
     * spot as an actor standing there would ({@link Collision#highestGround}), so one against a wall would count as on
     * top of it.
     */
    private void keepClear(Vector2 spot, float h) {
        int f = Ground.tile(spot.x), g = Ground.tile(spot.y);
        float reach = Hitbox.ACTOR.radius() + MARGIN;
        for (int side = -1; side <= 1; side += 2) {
            if (higher(f + side, g, h)) spot.x = side < 0
                ? Math.max(spot.x, f - 0.5f + reach) : Math.min(spot.x, f + 0.5f - reach);
            if (higher(f, g + side, h)) spot.y = side < 0
                ? Math.max(spot.y, g - 0.5f + reach) : Math.min(spot.y, g + 0.5f - reach);
        }
        // A higher tile touching only at a corner.
        if (Collision.highestGround(level, Hitbox.ACTOR, spot.x, spot.y) > h) spot.set(f, g);
    }

    private boolean higher(int f, int g, float h) {
        return !level.closed(f, g) && level.top(f, g) > h;
    }
}
