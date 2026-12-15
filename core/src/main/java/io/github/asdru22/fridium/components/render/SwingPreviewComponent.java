package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the area the own hero's weapon would hit, flat on the floor. Made anew each frame by
 * {@link io.github.asdru22.fridium.systems.render.SwingPreviewSystem}; {@link io.github.asdru22.fridium.systems.render.RenderSystem}
 * draws it with the floor shadows, under every actor, so the hero is never covered.
 *
 * @param polygon corners in world tiles as f, g pairs, convex; a triangle fan from the first fills it
 * @param h       height of the floor under the hero, in tiles
 * @param alpha   opacity
 */
public record SwingPreviewComponent(float[] polygon, float h, float alpha) implements Component {
}
