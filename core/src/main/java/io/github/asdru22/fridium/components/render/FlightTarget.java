package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: where a {@link FlightComponent} flies to. One implementation per kind of target, such as an entity in the
 * world; a point on the HUD can be another.
 */
public interface FlightTarget {
    /**
     * Puts the point to fly to, in world tiles, in {@code out}; false once the target is gone, and the flier vanishes.
     */
    boolean locate(World world, Vector3 out);

    /**
     * The middle of {@code entity}'s body, wherever it moves.
     */
    static FlightTarget entity(Entity entity) {
        return new EntityTarget(entity);
    }

    record EntityTarget(Entity entity) implements FlightTarget {
        /**
         * Tiles above the entity's feet to fly to: about the middle of the body.
         */
        private static final float AIM_H = 0.8f;

        @Override
        public boolean locate(World world, Vector3 out) {
            if (!world.contains(entity)) return false;
            var t = entity.getComponent(TransformComponent.class);
            if (t.isEmpty()) return false;
            out.set(t.get().pos).add(0, 0, AIM_H);
            return true;
        }
    }
}
