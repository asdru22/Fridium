package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashSet;
import java.util.Set;

/**
 * A dash in progress: the entity moves at {@code speed} tiles per second along {@code dir} for {@code remaining}
 * seconds, hitting each entity it passes through once. {@link io.github.asdru22.fridium.systems.ability.DashSystem}
 * moves it and removes this component when the dash ends.
 */
public final class DashComponent implements ControlComponent {
    /**
     * Unit vector of the dash, on the f and g axes.
     */
    public final Vector2 dir;
    /**
     * Tiles per second.
     */
    public final float speed;
    /**
     * What each entity passed through takes.
     */
    public final Hit hit;
    /**
     * Distance the hit pushes, in tiles, along {@link #dir}.
     */
    public final float knockback;
    /**
     * Entities already hit by this dash, so none is hit twice.
     */
    public final Set<Entity> struck = new HashSet<>();
    /**
     * Seconds left.
     */
    public float remaining;
    /**
     * Whether the dash kicks up dust this tick: only while the entity is on the floor. Clients draw the dust.
     */
    public boolean dust;

    public DashComponent(Vector2 dir, float speed, float seconds, Hit hit, float knockback) {
        this.dir = dir;
        this.speed = speed;
        this.remaining = seconds;
        this.hit = hit;
        this.knockback = knockback;
    }

    /**
     * Seconds the dash will still move the entity, in whole ticks of {@code tick} seconds: it moves for all of a tick
     * that starts with any time left. Counted down as the dash itself is, so rounding cannot tell them apart.
     */
    public float timeLeft(float tick) {
        int ticks = 0;
        for (float left = remaining; left > 0; left -= tick) ticks++;
        return ticks * tick;
    }
}
