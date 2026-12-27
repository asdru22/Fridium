package io.github.asdru22.fridium.physics;

/**
 * How many times a hero jumped in the air since it last stood on the ground. {@link Movement#steer} counts and resets it,
 * so the server and the client's prediction each keep one and agree on whether another jump is left. How many it may
 * make is {@link Movement.Params#airJumps}, apart from this: taking off what gives them and putting it on again in the
 * air brings no jump back.
 */
public final class AirJumps {
    public int used;
}
