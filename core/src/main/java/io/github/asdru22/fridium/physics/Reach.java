package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * Whether one point is close enough to another to act on it, such as a hero opening a chest or taking an item: near on
 * the floor and on about the same floor, so not through a ceiling.
 */
public final class Reach {
    private Reach() {
    }

    /**
     * Whether {@code b} is at most {@code radius} tiles from {@code a} on the f and g axes and at most {@code height}
     * tiles above or below it.
     */
    public static boolean within(Vector3 a, Vector3 b, float radius, float height) {
        float df = b.x - a.x, dg = b.y - a.y;
        return df * df + dg * dg <= radius * radius && Math.abs(b.z - a.z) <= height;
    }
}
