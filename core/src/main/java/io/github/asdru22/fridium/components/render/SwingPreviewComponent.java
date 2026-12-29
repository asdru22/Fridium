package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the area the own hero's weapon would hit, flat on the ground. Made anew each frame by
 * {@link io.github.asdru22.fridium.systems.render.world.SwingPreviewSystem};
 * {@link io.github.asdru22.fridium.systems.render.world.RenderSystem} draws it before the shadows on the same ground,
 * so the hero is never covered.
 *
 * @param polygon corners in world tiles as f, g pairs; a triangle fan from the first fills it
 * @param h       height of the ground under the hero, in tiles, also while it jumps
 * @param alpha   opacity
 */
public record SwingPreviewComponent(float[] polygon, float h, float alpha) implements Component {
}
