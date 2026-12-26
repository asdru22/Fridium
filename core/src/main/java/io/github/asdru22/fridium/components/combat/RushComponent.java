package io.github.asdru22.fridium.components.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.components.control.ControlComponent;
import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashSet;
import java.util.Set;

/**
 * Server side: lets a mob {@link Rush}, and how far it is with one.
 * {@link io.github.asdru22.fridium.systems.combat.RushSystem} drives it; {@code RushField} shows its line to clients.
 */
public final class RushComponent implements ControlComponent {
    public final Rush rush;
    public Phase phase = Phase.READY;
    /**
     * Seconds until the next rush may start.
     */
    public float cooldown;
    /**
     * Seconds of the wind-up in all, and left.
     */
    public float windup, windupLeft;
    /**
     * Unit vector of the line on the f and g axes, and where the mob will stop, both fixed as the wind-up starts.
     */
    public final Vector2 dir = new Vector2();
    public final Vector3 end = new Vector3();
    /**
     * Tiles from the start of the line to {@link #end}, and still to run.
     */
    public float length, left;
    /**
     * Whom this rush hit already, so none is hit twice.
     */
    public final Set<Entity> struck = new HashSet<>();
    /**
     * Whether it runs on the floor this tick, and so kicks up dust.
     */
    public boolean dust;
    /**
     * Whether nothing pushes it only because of this rush.
     */
    public boolean braced;
    /**
     * Whether the hit landing on it now came from behind, between the two hooks of
     * {@link io.github.asdru22.fridium.combat.perks.RushBreak}.
     */
    public boolean hitFromBehind;

    public RushComponent(Rush rush) {
        this.rush = rush;
    }

    /**
     * Whether its line is on the floor: it winds up or runs.
     */
    public boolean announced() {
        return phase == Phase.WINDUP || phase == Phase.RUNNING;
    }

    /**
     * Ends the wind-up, the rush lost; nothing for a mob that does not wind up.
     */
    public void interrupt() {
        if (phase == Phase.WINDUP) phase = Phase.BROKEN;
    }

    public enum Phase {
        /**
         * Waits for its cooldown and for somebody to rush at.
         */
        READY,
        WINDUP,
        RUNNING,
        /**
         * Interrupted: over as soon as its system runs.
         */
        BROKEN
    }
}
