package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ecs.Component;

import java.util.List;

/**
 * Client side: the electric wire this entity is. Kept up to date by {@code net.sync.WireField}. In the game
 * {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} drew it, with {@code WireDraw}.
 */
public final class WireLineComponent implements Component {
    /**
     * The points on the ground it runs between, in order; the first one again at the end if it closes a field.
     */
    public List<Vector3> corners = List.of();

    /**
     * Whether it closes a field, which reaches everything inside.
     */
    public boolean closed() {
        return corners.size() > 3 && corners.getFirst().equals(corners.getLast());
    }
}
