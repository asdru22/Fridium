package io.github.asdru22.fridium.components.physics;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Downward acceleration in tiles per second squared. Entities with gravity stand on the floor.
 */
public record GravityComponent(float accel) implements Component {
    /**
     * That of every actor: heroes, enemies and pets, and totems planted in the air. Clients predict their own hero with
     * it, so keep it shared.
     */
    public static final float ACTOR = 30;
}
