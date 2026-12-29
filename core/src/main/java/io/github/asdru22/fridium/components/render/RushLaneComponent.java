package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the lane on the floor from a mob to where the rush it announced stops. Kept up to date by
 * {@code net.sync.RushField}, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 */
public final class RushLaneComponent implements Component {
    public final Vector3 end = new Vector3();
    /**
     * Tiles to each side within which the rush hits.
     */
    public float halfWidth;
    /**
     * How far the mob is wound up, from 0 to 1; 1 while it runs.
     */
    public float charge;
}
