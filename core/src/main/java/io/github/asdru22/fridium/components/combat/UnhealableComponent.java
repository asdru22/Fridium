package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: nothing gives the entity health back ({@link io.github.asdru22.fridium.combat.Healing}), such as a totem,
 * whose health is the time it has left.
 */
public final class UnhealableComponent implements Component {
}
