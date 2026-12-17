package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * How clients see where an area effect reaches, such as a totem's: a circle on the floor ({@link AreaLook}) or a dome
 * over it ({@link DomeLook}). Server side data; each shape adds the component that sends it, so a holder such as
 * {@link io.github.asdru22.fridium.content.totems.TotemDef} never asks which shape it has.
 */
public interface AreaShape {
    /**
     * Shows this shape around {@code e}, {@code radius} tiles wide on the floor.
     */
    void mark(Entity e, float radius);
}
