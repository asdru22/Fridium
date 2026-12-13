package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Drops {@code remaining} arrows, one every {@code interval} seconds, onto random spots within {@code radius} tiles of
 * the entity's {@link io.github.asdru22.fridium.components.physics.TransformComponent}. {@link io.github.asdru22.fridium.systems.ability.ArrowRainSystem} drops them and despawns the
 * entity once the last one has landed.
 */
public final class ArrowRainComponent implements Component {
    public final Entity shooter;
    public final float radius;
    public final float interval;
    public final float knockback;
    /**
     * What each arrow deals.
     */
    public final Hit hit;
    public int remaining;
    /**
     * Seconds until the next arrow.
     */
    public float timer;
    /**
     * Seconds the entity stays after the last arrow is dropped, set when it is; negative before.
     */
    public float linger = -1;

    public ArrowRainComponent(Entity shooter, int arrows, float radius, float interval, float knockback, Hit hit) {
        this.shooter = shooter;
        this.remaining = arrows;
        this.radius = radius;
        this.interval = interval;
        this.knockback = knockback;
        this.hit = hit;
    }
}
