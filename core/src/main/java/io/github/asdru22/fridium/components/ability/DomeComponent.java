package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.DomeLook;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: a dome over the floor around the entity's
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent}, showing clients where an area effect
 * reaches, as {@link AreaComponent} does with a circle. Only its look: what acts in the area keeps its own radius. Sent
 * by {@code net.sync.DomeField}.
 *
 * @param radius radius on the floor in tiles
 */
public record DomeComponent(float radius, DomeLook look) implements Component {
}
