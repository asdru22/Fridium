package io.github.asdru22.fridium.content;

import io.github.asdru22.fridium.components.ability.DomeComponent;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * How a dome over an area looks: a see-through geodesic half sphere of flat triangles, coloured by height from
 * {@code bottom} at the floor through {@code middle} to {@code top} at its peak, each triangle edged in {@code edge}.
 * Server side data, sent to clients with the dome's radius
 * ({@link io.github.asdru22.fridium.net.Protocol.EntityState#domeRadius} and the {@code dome} fields). Colours are
 * RGBA8888 ({@code 0xRRGGBBAA}), as {@link AreaLook#rgba}; their alpha is how see-through that part is.
 *
 * @param pulse true to throb in opacity, to draw the eye; false to stay steady
 */
public record DomeLook(int bottom, int middle, int top, int edge, boolean pulse) implements AreaShape {
    /**
     * Blue at the floor to pale yellow at the peak, darkly edged: where allies are shielded.
     */
    public static final DomeLook SHIELD = new DomeLook(0xFFDB00A0, 0xFFDB00A0, 0xFFDB00A0, 0xFFF4BE8E, false);
    /**
     * Green, brightly edged: where allies are healed.
     */
    public static final DomeLook MENDING = new DomeLook(0x4FC46AA0, 0x4FC46AA0, 0x4FC46AA0, 0xC8F5C08E, false);

    @Override
    public void mark(Entity e, float radius) {
        e.addComponent(DomeComponent.class, new DomeComponent(radius, this));
    }
}
