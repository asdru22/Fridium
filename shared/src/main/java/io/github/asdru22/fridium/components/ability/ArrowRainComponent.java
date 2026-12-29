package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Drops {@code remaining} arrows, one every {@code interval} seconds, onto random spots within the radius of the
 * entity's {@link AreaComponent}, around its {@link io.github.asdru22.fridium.components.physics.TransformComponent}:
 * the circle players see is where arrows land. {@link io.github.asdru22.fridium.systems.ability.ArrowRainSystem} drops them and despawns the
 * entity once the last one has landed.
 */
public final class ArrowRainComponent implements Component {
    public final Entity shooter;
    public final float interval;
    public final float knockback;
    /**
     * What each arrow deals.
     */
    public final Hit hit;
    public int remaining;
    /**
     * Whether its arrows stay where they land ({@link io.github.asdru22.fridium.combat.KeptArrows}).
     */
    public boolean keeps;
    /**
     * Seconds until the next arrow.
     */
    public float timer;
    /**
     * Seconds the entity stays after the last arrow is dropped, set when it is; negative before.
     */
    public float linger = -1;

    public ArrowRainComponent(Entity shooter, int arrows, float interval, float knockback, Hit hit) {
        this.shooter = shooter;
        this.remaining = arrows;
        this.interval = interval;
        this.knockback = knockback;
        this.hit = hit;
    }

    /**
     * This rain, of arrows that stay.
     */
    public ArrowRainComponent keeping() {
        keeps = true;
        return this;
    }
}
