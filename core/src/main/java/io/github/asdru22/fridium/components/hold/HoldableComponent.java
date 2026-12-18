package io.github.asdru22.fridium.components.hold;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.systems.hold.HoldRule;

/**
 * Server side, on a thing a hero uses by holding the button on it, such as a door or a grave
 * ({@link io.github.asdru22.fridium.systems.hold.HoldSystem}): how long and how close, and its {@link HoldRule}.
 *
 * @param seconds how long the button must be held, in reach the whole time
 * @param reach   how close the holding hero must stay
 * @param rule    what else the hold needs, which is what tells one kind of thing from another
 */
public record HoldableComponent(float seconds, Reach.Range reach, HoldRule rule) implements Component {
}
