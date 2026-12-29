package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.content.enemies.EnemyDef;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: shows the health of a boss at the top of the window, in place of a bar over its head. Kept by
 * {@code net.sync.BossField}, drawn by {@link io.github.asdru22.fridium.systems.render.hud.BossBarSystem}.
 */
public final class BossBarComponent implements Component {
    /**
     * Fraction of the bar the trail drains per second.
     */
    private static final float TRAIL_SPEED = 0.6f;

    /**
     * Who it is, for its name.
     */
    public final EnemyDef boss;
    private final Trail trail = new Trail(TRAIL_SPEED);
    /**
     * The fraction last frame.
     */
    private float shown;

    public BossBarComponent(EnemyDef boss) {
        this.boss = boss;
    }

    /**
     * Shows {@code fraction} of the health, {@code delta} seconds after the last call.
     */
    public void update(float delta, float fraction) {
        if (fraction < shown) trail.hold();
        shown = fraction;
        trail.update(delta, fraction);
    }

    /**
     * The fraction the trail still shows; at least the current one.
     */
    public float trail() {
        return trail.value();
    }
}
