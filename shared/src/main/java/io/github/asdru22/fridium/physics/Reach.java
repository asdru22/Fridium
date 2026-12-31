package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;

/**
 * Whether one point is close enough to another to act on it, such as a hero opening a chest or taking an item. What
 * strikes a body is measured by its {@link Hitbox}, and whether anything is between them is up to {@link Sight}.
 */
public final class Reach {
    private Reach() {
    }

    /**
     * Whether {@code b} is at most {@code tiles} from {@code a}, up and down as along the floor.
     */
    public static boolean within(Vector3 a, Vector3 b, float tiles) {
        return a.dst2(b) <= tiles * tiles;
    }
}
