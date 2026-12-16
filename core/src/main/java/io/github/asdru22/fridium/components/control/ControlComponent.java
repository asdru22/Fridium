package io.github.asdru22.fridium.components.control;

import io.github.asdru22.fridium.ecs.Component;

/**
 * A component that lets its entity act: walk, jump, attack, dash, aim. {@link
 * io.github.asdru22.fridium.systems.combat.DeathSystem} takes every one away when the entity starts dying, so a new
 * way to act only needs to implement this, not an edit there.
 */
public interface ControlComponent extends Component {
}
