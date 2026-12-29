package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the grappling hook this hero threw, drawn on its rope from wherever the hero is drawn. Kept up to date by
 * {@code net.sync.HookField}, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 */
public final class HookLineComponent implements Component {
    /**
     * Where the hook is.
     */
    public final Vector3 head = new Vector3();
}
