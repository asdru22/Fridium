package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the depth {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} last drew the entity at
 * (higher is closer to the camera). It can differ from the position's own depth, as for a door sorted at the back of
 * its tile, so what picks the thing under the cursor reads it to agree with what the player sees in front.
 */
public final class DrawDepthComponent implements Component {
    public float depth;
}
