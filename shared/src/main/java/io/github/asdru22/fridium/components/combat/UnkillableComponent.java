package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: hits never take the entity's health below {@link #FLOOR}, so it never dies; after {@link #seconds}
 * without a hit its health refills.
 */
public final class UnkillableComponent implements Component {
    public static final double FLOOR = 1;
    public final float seconds;
    /**
     * Seconds since the last hit.
     */
    public float idle;

    public UnkillableComponent(float seconds) {
        this.seconds = seconds;
    }
}
