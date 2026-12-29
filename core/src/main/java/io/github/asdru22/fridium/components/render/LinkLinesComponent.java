package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: lines on the floor from this entity to those it is linked to. Which ones comes from
 * {@code net.sync.LinksField}; {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} draws the lines.
 */
public final class LinkLinesComponent implements Component {
    /**
     * Ids of the entities at the other end of each line.
     */
    public int[] to = {};
    /**
     * Where those entities are drawn, set anew every frame by
     * {@link io.github.asdru22.fridium.systems.render.world.LinkEndsSystem}. The positions are theirs: never change
     * them.
     */
    public final List<Vector3> ends = new ArrayList<>();
}
