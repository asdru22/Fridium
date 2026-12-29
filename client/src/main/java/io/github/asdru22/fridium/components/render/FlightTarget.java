package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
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

    /**
     * A point on the window, such as a HUD icon: {@code point} in screen pixels with the origin at the window's
     * bottom-left corner, read anew each frame, so it follows the HUD's layout and the camera. Flown to as the floor
     * point drawn there; give the flier {@link VisualComponent#OVERLAY}, so the world does not hide it on the way.
     */
    static FlightTarget screen(Vector2 point, Viewport viewport, IsoView view) {
        return new ScreenTarget(point, viewport, view, new Vector2());
    }

    record ScreenTarget(Vector2 point, Viewport viewport, IsoView view, Vector2 scratch) implements FlightTarget {
        @Override
        public boolean locate(World world, Vector3 out) {
            // Unproject takes y down from the window's top.
            viewport.unproject(scratch.set(point.x, Gdx.graphics.getHeight() - point.y));
            view.screenToWorld(scratch.x, scratch.y, Level.FLOOR_H, scratch);
            out.set(scratch.x, scratch.y, Level.FLOOR_H);
            return true;
        }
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
