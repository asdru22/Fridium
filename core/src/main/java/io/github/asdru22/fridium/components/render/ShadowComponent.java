package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * A dark ellipse on the floor below the entity, drawn by {@link io.github.asdru22.fridium.systems.render.RenderSystem} above
 * the floor tiles and under every actor. It shrinks and fades as the entity rises, so jumps and arcing arrows read as
 * height.
 *
 * @param width width in game pixels when the entity stands on the floor; the ellipse is half as tall, like a tile; rounded to whole pixels when drawn
 * @param lift  game pixels from the entity's position up to the shadow's centre: where the sprite's feet are drawn,
 *              since sprites have empty rows below them
 */
public record ShadowComponent(float width, float lift) implements Component {
    public ShadowComponent {
        if (width < 1) throw new IllegalArgumentException("Shadow width must be at least 1");
    }
}
