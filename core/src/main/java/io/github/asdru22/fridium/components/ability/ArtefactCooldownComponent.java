package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.ecs.Component;

/**
 * On a hero that used an active artefact: how long before it may use one again. Server side it is counted down by
 * {@link io.github.asdru22.fridium.systems.ability.ArtefactSystem}; clients keep a mirror on the own hero, set from
 * each snapshot, for the HUD's wipe.
 */
public final class ArtefactCooldownComponent implements Component {
    /**
     * Seconds left, 0 when ready.
     */
    public float left;
    /**
     * Seconds the last use's cooldown lasted in all.
     */
    public float total;

    public boolean ready() {
        return left <= 0;
    }

    public void start(float seconds) {
        left = seconds;
        total = seconds;
    }

    /**
     * How much of the cooldown is still to run, from 1 just after a use to 0 when ready.
     */
    public float fractionLeft() {
        return total > 0 ? Math.max(0, Math.min(1, left / total)) : 0;
    }
}
