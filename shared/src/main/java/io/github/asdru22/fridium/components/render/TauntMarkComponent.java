package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the ">:(" a mob shows over its head for {@link #SECONDS} each time it is taunted. Set from the server's
 * taunt counter by {@code TauntField}; {@link io.github.asdru22.fridium.systems.render.hud.TauntMarkSystem} counts it
 * down and draws it.
 */
public final class TauntMarkComponent implements Component {
    /**
     * Seconds the mark stays up.
     */
    public static final float SECONDS = 1;
    /**
     * Seconds the mark takes to pop up, and to fade at the end.
     */
    private static final float POP = 0.12f, FADE = 0.25f;

    /**
     * The last taunt counter seen; negative before the first snapshot, so a mob taunted before it came into view shows
     * no mark.
     */
    private int seq = -1;
    private float left;

    /**
     * Shows the mark if {@code next} is a new count.
     */
    public void see(int next) {
        if (seq >= 0 && next != seq) left = SECONDS;
        seq = next;
    }

    public void update(float delta) {
        left = Math.max(0, left - delta);
    }

    public boolean shown() {
        return left > 0;
    }

    /**
     * How far it has popped up, 0 to 1, overshooting a little in between for a bounce.
     */
    public float pop() {
        float t = Math.clamp((SECONDS - left) / POP, 0f, 1f);
        return t < 1 ? t * 1.3f : 1;
    }

    public float alpha() {
        return Math.clamp(left / FADE, 0f, 1f);
    }
}
