package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Server side: its entity holds a guard up toward its aim, given and taken by
 * {@link io.github.asdru22.fridium.combat.effects.RaiseGuard}. Sent to clients by {@code GuardField}, which draw a wall
 * where it blocks; the blocking itself is {@link io.github.asdru22.fridium.combat.perks.FrontBlock}'s.
 *
 * @param arc degrees it blocks in all, around the aim
 */
public record GuardComponent(float arc) implements ControlComponent {
}
