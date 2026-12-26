package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.render.AreaReach;

/**
 * A circle on the floor around the entity's {@link io.github.asdru22.fridium.components.physics.TransformComponent},
 * marking where an area effect reaches. Its radius, outline and fill colours and pulse come from the server's
 * {@link io.github.asdru22.fridium.components.ability.AreaComponent} through
 * {@code net.sync.AreaField}. Drawn by
 * {@link io.github.asdru22.fridium.systems.render.RenderSystem} above the floor tiles and under every actor.
 */
public final class AreaIndicatorComponent implements Component {
    /**
     * Its radius, pulse and age.
     */
    public final AreaReach area;
    /**
     * Colour of the circle's 1-pixel edge and of its inside, alpha 0 for none; set in place, never shared.
     */
    public final Color outline = new Color(Color.WHITE), fill = new Color(Color.CLEAR);

    public AreaIndicatorComponent() {
        this(new AreaReach());
    }

    /**
     * A circle that reaches, pulses and ages with {@code area}, shared with another shape.
     */
    AreaIndicatorComponent(AreaReach area) {
        this.area = area;
    }
}
