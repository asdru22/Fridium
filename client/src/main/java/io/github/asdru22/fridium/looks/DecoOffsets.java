package io.github.asdru22.fridium.looks;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.content.blocks.BlockDef;

import java.util.SplittableRandom;

/**
 * Client side: how far a {@link BlockDef#scattered scattered} block, such as a bush, stands from its tile's center, so
 * rows of the same one do not line up like a grid. Rolled from the tile's position rather than from a shared random, so every client, every
 * frame and the creative mode agree without the map storing it.
 */
public final class DecoOffsets {
    /**
     * Furthest such a block stands from its tile's center, in pixels of the unturned view: well inside the tile's
     * top, which reaches {@code 2 * Iso.UNIT} pixels sideways and {@code Iso.UNIT} up and down.
     */
    public static final float MAX_PIXELS = 2;

    private DecoOffsets() {
    }

    /**
     * Sets {@code out} to the offset in tiles (f, g) of the scattered block on tile (f, g), between 0 and
     * {@link #MAX_PIXELS} pixels long in any direction.
     */
    public static Vector2 of(int f, int g, Vector2 out) {
        var rng = new SplittableRandom(((long) f << 32) ^ (g & 0xFFFFFFFFL));
        double angle = rng.nextDouble(2 * Math.PI);
        // Square root so the offsets spread evenly over the disc instead of crowding its center.
        double length = MAX_PIXELS * Math.sqrt(rng.nextDouble());
        float dx = (float) (Math.cos(angle) * length), dy = (float) (Math.sin(angle) * length);
        // Inverse of Iso.screenX and Iso.screenY on flat ground: dx = (df - dg) 2 UNIT, dy = (df + dg) UNIT.
        float sum = dy / Iso.UNIT, difference = dx / (2 * Iso.UNIT);
        return out.set((sum + difference) / 2, (sum - difference) / 2);
    }
}
