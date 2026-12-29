package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.combat.Slam;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * Server side: lets a mob {@link Slam}, and how far it is with one.
 * {@link io.github.asdru22.fridium.systems.combat.SlamSystem} drives it; {@code SlamField} shows its area to clients.
 */
public final class SlamComponent implements ControlComponent {
    public final Slam slam;
    /**
     * Seconds until the next slam may start.
     */
    public float cooldown;
    /**
     * Seconds of the wind-up in all, and left; 0 while it does not wind up.
     */
    public float windup, windupLeft;
    /**
     * Whether nothing pushes it only because of this slam.
     */
    public boolean braced;

    public SlamComponent(Slam slam) {
        this.slam = slam;
        cooldown = slam.cooldown();
    }

    /**
     * Whether its area is on the floor.
     */
    public boolean announced() {
        return windupLeft > 0;
    }
}
