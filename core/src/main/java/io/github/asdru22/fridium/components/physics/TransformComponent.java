package io.github.asdru22.fridium.components.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Position in isometric world space, in tiles: x is the f axis, y is the g axis, z is the height h.
 * Logic works only in this space; {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} projects it to
 * the screen.
 */
public final class TransformComponent implements Component {
    public final Vector3 pos;

    public TransformComponent(float f, float g, float h) {
        pos = new Vector3(f, g, h);
    }
}
