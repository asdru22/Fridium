package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * What a {@link Strike} does when its wind-up ends: implementations are in {@code combat/strikes/}.
 */
public interface StrikeBlow {
    /**
     * Whether the striker needs a clear walkable line to its foe: it then only winds up with one, and walks closer
     * without one.
     */
    default boolean needsSight() {
        return false;
    }

    /**
     * Whether it lands the moment the wind-up ends, so a foe out of reach or {@link Combat#invulnerable} by then escapes
     * it. One that does not, such as a shot, is let go anyway, and whatever it lets go hits or misses on its own.
     */
    default boolean landsAtOnce() {
        return true;
    }

    /**
     * Delivers the blow. Called outside {@link World} iteration, so it may spawn entities.
     */
    void deliver(Delivery delivery);

    /**
     * @param offset    from the striker to the target along the floor, in tiles
     * @param knockback tiles the blow pushes its target
     */
    record Delivery(World world, Entity striker, Entity target, Vector2 offset, float knockback, HitResolver hits,
                    RandomGenerator rng) {
        /**
         * Unit vector from the striker to the target along the floor.
         */
        public Vector2 direction() {
            return offset.isZero() ? new Vector2(1, 0) : new Vector2(offset).nor();
        }
    }
}
