package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.ecs.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * Whom something that hurts whoever stays in it, such as an electric wire, hurt a moment ago, and how long it leaves each
 * of them alone, whether it still stands there or not. Server side.
 */
public final class HitWaits {
    /**
     * Seconds of rounding that never make a foe wait a tick longer.
     */
    private static final float EPSILON = 1e-4f;

    private final Map<Entity, Float> left = new HashMap<>();

    /**
     * {@code delta} seconds passed.
     */
    public void pass(float delta) {
        left.replaceAll((foe, wait) -> wait - delta);
        left.values().removeIf(wait -> wait <= EPSILON);
    }

    /**
     * Whether {@code foe} may be hurt now.
     */
    public boolean over(Entity foe) {
        return !left.containsKey(foe);
    }

    /**
     * {@code foe} was hurt now, and is not again for {@code seconds}.
     */
    public void start(Entity foe, float seconds) {
        left.put(foe, seconds);
    }
}
