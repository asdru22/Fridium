package io.github.asdru22.fridium.components.level;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side, on a mob that keeps a door shut: how long nobody has reached it, so it can never lock the party in
 * ({@link io.github.asdru22.fridium.systems.level.StuckKeeperSystem}).
 */
public final class KeeperComponent implements Component {
    /**
     * Seconds since it last hit or was hit, counted only while a hero could have reached it.
     */
    public float quiet;
    /**
     * Its health last tick, so damage that lands as no hit counts too.
     */
    public double health;
}
