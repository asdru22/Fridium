package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * A dark ellipse on the floor below the entity, drawn by
 * {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} above the floor tiles and under every actor. It
 * shrinks and fades as the entity rises, so jumps and arcing arrows read as height.
 *
 * @param width width in game pixels when the entity stands on the floor; the ellipse is half as tall, like a tile; rounded to whole pixels when drawn
 * @param lift  game pixels from the entity's position up to the shadow's centre: where the sprite's feet are drawn,
 *              since sprites have empty rows below them
 * @param shift game pixels to move the shadow right of the 16 pixel sprite's centre, for sprites narrower than that
 *              and drawn from the left edge
 */
public record ShadowComponent(float width, float lift, float shift) implements Component {
    public ShadowComponent {
        if (width < 1) throw new IllegalArgumentException("Shadow width must be at least 1");
    }

    public ShadowComponent(float width, float lift) {
        this(width, lift, 0);
    }
}
