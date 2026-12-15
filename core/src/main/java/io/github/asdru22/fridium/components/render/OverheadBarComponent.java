package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Shows a bar over the entity while the cursor is over it and for {@link #SHOW_AFTER_HIT} seconds after it is hit: its
 * health, or for something without health, such as a totem, the time it has left ({@code LifetimeComponent}). Lost
 * health first shows as a light "trail" that drains after a short delay, so each hit reads clearly. Give it to other
 * characters and totems, not the player. {@link io.github.asdru22.fridium.systems.render.OverheadBarSystem} updates and draws it.
 */
public final class OverheadBarComponent implements Component {
    public static final float SHOW_AFTER_HIT = 2.5f;
    /**
     * Seconds to fade in or out.
     */
    private static final float FADE = 0.2f;
    /**
     * Fraction of the bar the trail drains per second.
     */
    private static final float TRAIL_SPEED = 0.8f;

    /**
     * Colour of the filled part: the team's for health, its own for other bars.
     */
    public final Color fill;
    private final Trail trail = new Trail(TRAIL_SPEED);
    private float shownFor;
    private float alpha;

    public OverheadBarComponent(Color fill) {
        this.fill = fill;
    }

    /**
     * Shows the bar for a while and holds the trail; call when the entity is hit.
     */
    public void reveal() {
        shownFor = SHOW_AFTER_HIT;
        trail.hold();
    }

    public void update(float delta, boolean hovered, float fraction) {
        shownFor = Math.max(0, shownFor - delta);
        float target = hovered || shownFor > 0 ? 1 : 0;
        float step = delta / FADE;
        alpha = target > alpha ? Math.min(target, alpha + step) : Math.max(target, alpha - step);
        trail.update(delta, fraction);
    }

    public float alpha() {
        return alpha;
    }

    /**
     * The health fraction the trail still shows; at least the current fraction.
     */
    public float trail() {
        return trail.value();
    }
}
