package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.render.AreaReach;

/**
 * A see-through dome over the floor around the entity's
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent}, marking where an area effect reaches, as
 * {@link AreaIndicatorComponent} does with a circle. Its radius, colours and pulse come from the server's
 * {@link io.github.asdru22.fridium.components.ability.DomeComponent} through {@code net.sync.DomeField}. Drawn by
 * {@link io.github.asdru22.fridium.systems.render.RenderSystem} in two halves: the far one behind what stands inside it,
 * the near one in front, over the circle it stands on. Colours are set in place, never shared; their alpha is how see-through that part is.
 */
public final class DomeIndicatorComponent implements Component {
    /**
     * Its radius on the floor, pulse and age.
     */
    public final AreaReach area = new AreaReach();
    /**
     * Colour of the triangles at the floor, halfway up and at the peak; heights between blend them.
     */
    public final Color bottom = new Color(Color.WHITE), middle = new Color(Color.WHITE), top = new Color(Color.WHITE);
    /**
     * Colour of the lines along each triangle's edges.
     */
    public final Color edge = new Color(Color.BLACK);
    /**
     * The circle the dome stands on, sharing its {@link #area}: shows which ground is inside, above all where the map's
     * end cuts the dome open.
     */
    public final AreaIndicatorComponent floor = new AreaIndicatorComponent(area);
}
