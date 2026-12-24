package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.DashHits;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * A dash in progress: the entity moves at {@code speed} tiles per second along {@code dir} for {@code remaining}
 * seconds, hitting whom its {@link #hits} say. {@link io.github.asdru22.fridium.systems.ability.DashSystem}
 * moves it and removes this component when the dash ends.
 */
public final class DashComponent implements ControlComponent {
    /**
     * Unit vector of the dash, on the f and g axes.
     */
    public final Vector2 dir;
    /**
     * Tiles per second; 0 for a leap on the spot.
     */
    public final float speed;
    /**
     * Whom it hits, and when.
     */
    public final DashHits hits;
    /**
     * Mana paid for it that an upgrade may still give back: 0 for a free one, and once some was given back.
     */
    public double paid;
    /**
     * Seconds left.
     */
    public float remaining;
    /**
     * Whether the dash kicks up dust this tick: only while the entity is on the floor. Clients draw the dust.
     */
    public boolean dust;

    public DashComponent(Vector2 dir, float speed, float seconds, DashHits hits, double paid) {
        this.dir = dir;
        this.speed = speed;
        this.remaining = seconds;
        this.hits = hits;
        this.paid = paid;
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
