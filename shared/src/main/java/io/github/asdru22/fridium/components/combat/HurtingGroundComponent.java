package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitWaits;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: a circle on the floor around the entity's
 * {@link io.github.asdru22.fridium.components.physics.TransformComponent} that hurts the foes of {@link #owner} in it
 * again and again, for as long as the entity is there.
 * {@link io.github.asdru22.fridium.systems.combat.HurtingGroundSystem} runs it; how it looks and when it ends is up to
 * the {@link io.github.asdru22.fridium.combat.spawn.AreaFlash} it is on.
 */
public final class HurtingGroundComponent implements Component {
    /**
     * Who made it: it goes when its owner leaves, and stays when it dies.
     */
    public final Entity owner;
    /**
     * What it deals to a foe each time.
     */
    public final Hit hit;
    /**
     * Tiles it reaches.
     */
    public final float radius;
    /**
     * Seconds between two times it hurts the same foe.
     */
    public final float every;
    /**
     * Whom it hurt a moment ago.
     */
    public final HitWaits waits = new HitWaits();

    public HurtingGroundComponent(Entity owner, Hit hit, float radius, float every) {
        this.owner = owner;
        this.hit = hit;
        this.radius = radius;
        this.every = every;
    }
}
