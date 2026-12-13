package io.github.asdru22.fridium.components.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Tiles per second, on the same axes as {@link TransformComponent}.
 */
public final class VelocityComponent implements Component {
    public final Vector3 v = new Vector3();
}
