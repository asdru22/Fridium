package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the see-through wall in front of an entity whose guard is up, standing where hits are blocked. Kept up
 * to date by {@code net.sync.GuardField}, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 */
public final class GuardWallComponent implements Component {
    /**
     * Degrees the wall spans, around {@link #dir}.
     */
    public float arc;
    /**
     * Where the guard points, as the server last said, on the f and g axes. The own hero's wall follows its
     * {@link io.github.asdru22.fridium.components.control.AimComponent} instead, so it turns with the mouse at once.
     */
    public final Vector2 dir = new Vector2(0, -1);
}
