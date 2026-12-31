package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;

/**
 * Tiles between a point and a body ({@link Hitbox#gap}), 0 both for a point inside it.
 *
 * @param floor along the floor
 * @param up    up or down
 */
public record Gap(float floor, float up) {
    /**
     * That between two points, for what has no body.
     */
    public static Gap between(Vector3 a, Vector3 b) {
        return new Gap(Vector2.dst(a.x, a.y, b.x, b.y), Math.abs(a.z - b.z));
    }

    /**
     * Tiles straight from one to the other.
     */
    public float length() {
        return (float) Math.hypot(floor, up);
    }
}
