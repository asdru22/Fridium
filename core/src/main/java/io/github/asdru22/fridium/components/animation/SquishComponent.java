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
     * Jumps in the air it made since the ground, as the drawn snapshot says. The own hero's are those of its
     * {@link io.github.asdru22.fridium.components.net.PredictionComponent} instead.
     */
    public int airJumps;
    /**
     * How many of them were told as {@link #jumped}; negative before its first frame.
     */
    public int toldAirJumps = -1;
    /**
     * Whether it was drawn on the ground since the last one was told. Only then does a count of none start a new flight:
     * a corrected prediction may lose a jump for a moment and make it again.
     */
    public boolean rested;
    /**
     * Whether it started a jump, or landed from a height, this very frame.
     */
    public boolean jumped, landed;
}
