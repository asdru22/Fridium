package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.ReachShape;

/**
 * Where an attack hits, for what is no target of its own: things that are struck, such as kegs, and blocks.
 */
@FunctionalInterface
public interface StruckArea {
    /**
     * Whether it hits something that stands at {@code feet} and is as large as {@code body}. A block counts as a cylinder
     * as wide as it is and as tall as its top, with no height at all if it is flat.
     */
    boolean reaches(Vector3 feet, Hitbox body);

    /**
     * All within {@code reach} of {@code at}.
     */
    static StruckArea around(Vector3 at, ReachShape reach) {
        return (feet, body) -> reach.reaches(body.gap(at, feet));
    }

    /**
     * The block the point {@code into} is inside of, such as one that stopped a shot. Blocks are square, so one at the
     * corner of its tile counts too.
     */
    static StruckArea at(Vector3 into) {
        return (feet, body) -> Math.abs(into.x - feet.x) <= body.radius() && Math.abs(into.y - feet.y) <= body.radius()
            && into.z > feet.z && into.z <= feet.z + body.height();
    }
}
