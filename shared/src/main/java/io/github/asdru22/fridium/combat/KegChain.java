package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.ecs.Entity;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Server side: kegs that set each other off, one after another, so that there is always a last one. Shared by all that
 * wait in it ({@link io.github.asdru22.fridium.components.ability.KegComponent#chain}).
 */
public final class KegChain {
    /**
     * Those that still have to blow up, the next one first.
     */
    public final Deque<Entity> next = new ArrayDeque<>();
    /**
     * How many blew up so far.
     */
    public int blown;
    /**
     * Seconds until the next one does.
     */
    public float wait;
}
