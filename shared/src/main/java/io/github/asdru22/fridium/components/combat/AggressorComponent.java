package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on whoever landed a hit on someone of the heroes' team, pets and totems included: how long ago the last
 * one was. {@link io.github.asdru22.fridium.combat.HitResolver} sets it, and
 * {@link io.github.asdru22.fridium.systems.combat.HitReactionSystem} counts it.
 */
public final class AggressorComponent implements Component {
    /**
     * Seconds since the last hit.
     */
    public float ago;
}
