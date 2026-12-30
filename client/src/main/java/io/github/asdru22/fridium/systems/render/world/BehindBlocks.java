package io.github.asdru22.fridium.systems.render.world;

import io.github.asdru22.fridium.Iso;

import java.util.ArrayList;
import java.util.List;

/**
 * Who a block could hide this frame: the heroes and mobs drawn, by where they are on screen and how deep. Each frame,
 * {@link #clear}, {@link #add} everyone, then ask {@link #hidden}.
 */
final class BehindBlocks {
    /**
     * Size of a block's sprite in pixels.
     */
    private static final float BLOCK = 16;

    private final List<Body> bodies = new ArrayList<>();

    void clear() {
        bodies.clear();
    }

    /**
     * Someone whose sprite's place on screen is (x, y), in game pixels, drawn at {@code depth}.
     */
    void add(float x, float y, float depth) {
        bodies.add(new Body(x, y, depth));
    }

    /**
     * Whether a block at (x, y) on screen, drawn at {@code depth}, covers some of anybody behind it.
     */
    boolean hidden(float x, float y, float depth) {
        for (var b : bodies) {
            // Smaller depths are drawn first, so they are behind.
            if (b.depth < depth
                && x < b.x + Iso.BODY_RIGHT && b.x + Iso.BODY_LEFT < x + BLOCK
                && y < b.y + Iso.BODY_TOP && b.y + Iso.BODY_BOTTOM < y + BLOCK) return true;
        }
        return false;
    }

    private record Body(float x, float y, float depth) {
    }
}
