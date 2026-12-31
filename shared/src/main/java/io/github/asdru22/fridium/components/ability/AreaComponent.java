package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a circle on the floor around the entity's
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent}, showing clients where an area effect
 * reaches. Only its look: what acts in the area keeps its own radius. Sent by
 * {@code net.sync.AreaField}, or by {@code PropSender} for a prop that is in no snapshot.
 *
 * @param radius radius in tiles
 */
public record AreaComponent(float radius, AreaLook look) implements Component {
}
