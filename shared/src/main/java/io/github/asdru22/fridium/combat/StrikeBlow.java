package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.random.RandomGenerator;

/**
 * What a {@link Strike} does when its wind-up ends: implementations are in {@code combat/strikes/}.
 */
public interface StrikeBlow {
    /**
     * Whether nothing is in the way of it from {@code striker}, standing at {@code at}, to {@code foe}, standing at
     * {@code feet}. The striker only winds up without, and walks on until there is nothing.
     */
    default boolean open(HitResolver hits, Entity striker, Vector3 at, Entity foe, Vector3 feet) {
        return hits.open(HitboxComponent.middle(striker, at), foe, feet);
    }

    /**
     * Whether it lands the moment the wind-up ends, so a foe out of reach, behind a wall or {@link Combat#invulnerable} by then escapes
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
