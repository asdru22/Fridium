package io.github.asdru22.fridium.components.audio;

import io.github.asdru22.fridium.ecs.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Client side: what a replica was last seen doing, so that {@code systems/net/StateSounds} is heard once when it changes.
 */
public final class HeardStateComponent implements Component {
    /**
     * Seconds its dash had left; 0 when it did not dash.
     */
    public float dashLeft;
    /**
     * How many times it was taunted.
     */
    public int taunts;
    /**
     * How full its charged Light Beam was, 0 without one, and whether it held an endless one.
     */
    public float charge;
    public boolean beam;
    /**
     * By effect id, seconds each effect it had had been running.
     */
    public final Map<String, Float> effects = new HashMap<>();
}
