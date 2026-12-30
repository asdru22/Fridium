package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.physics.Reach;

/**
 * Where an attack hits, for what is no target of its own: things that are struck, such as kegs, and blocks.
 */
@FunctionalInterface
public interface StruckArea {
    /**
     * Whether it hits something that stands at {@code feet} and is {@code radius} tiles wide to each side, 0 for a point.
     */
    boolean reaches(Vector3 feet, float radius);

    /**
     * Tiles above or below that an attack on the ground reaches.
     */
    float HEIGHT = 1.5f;

    /**
     * All within {@code radius} tiles of {@code at}, at most {@link #HEIGHT} above or below it.
     */
    static StruckArea around(Vector3 at, float radius) {
        return (feet, wide) -> Reach.within(at, feet, radius + wide, HEIGHT);
    }
}
