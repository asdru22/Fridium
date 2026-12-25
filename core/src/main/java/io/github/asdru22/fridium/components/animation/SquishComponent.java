package io.github.asdru22.fridium.components.animation;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the squish of an actor landing from a height.
 */
public final class SquishComponent implements Component {
    /**
     * Whether it was off the ground last frame.
     */
    public boolean airborne;
    /**
     * Height, in blocks, of the ground it last stood on.
     */
    public float takeoff;
    /**
     * Seconds of squish left; 0 for none.
     */
    public float left;
    /**
     * How much the running squish widens and flattens the sprite, as a share of its size.
     */
    public float strength;
    /**
     * Whether it jumped or hopped since it last stood on the ground, rather than walking off an edge.
     */
    public boolean rising;
    /**
     * Whether it started a jump, or landed from a height, this very frame.
     */
    public boolean jumped, landed;
}
