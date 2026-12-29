package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the area on the floor around a mob that its announced slam hits, less what has cover. Kept up to date by
 * {@code net.sync.SlamField}, drawn by {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 */
public final class SlamAreaComponent implements Component {
    /**
     * Tiles around the mob it reaches.
     */
    public float radius;
    /**
     * How far the mob is wound up, from 0 to 1.
     */
    public float charge;
}
