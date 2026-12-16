package io.github.asdru22.fridium.systems.animation;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.animation.SquishComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;

/**
 * Client side: squishes an actor that lands at least one block below where it left the ground, more the farther it
 * dropped: wide and short, then a small overshoot the other way. The drop counts from the ground left rather than the
 * highest point, as a plain jump already rises over a block. Seen only from the replica's height; the server never
 * knows. Add it after prediction and before the render systems.
 */
public final class SquishSystem implements GameSystem {
    /**
     * Seconds a squish lasts.
     */
    private static final float DURATION = 0.2f;
    /**
     * Strength of a one block drop, what each further block adds, and the most.
     */
    private static final float STRENGTH = 0.2f, PER_BLOCK = 0.1f, MAX_STRENGTH = 0.4f;
    /**
     * Share of the squish spent flattened; the rest is the overshoot, this strong next to it.
     */
    private static final float FLAT = 0.7f, OVERSHOOT = 0.3f;

    private final Level level;

    public SquishSystem(Level level) {
        this.level = level;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TransformComponent.class, SquishComponent.class, (e, t, s) -> {
            float ground = Collision.ground(level, t.pos.x, t.pos.y, t.pos.z);
            s.left = Math.max(0, s.left - delta);
            if (t.pos.z > ground + Collision.EPSILON) {
                s.airborne = true;
            } else {
                float drop = s.takeoff - ground;
                if (s.airborne && drop >= Level.FLOOR_H - Collision.EPSILON) {
                    s.strength = Math.min(MAX_STRENGTH, STRENGTH + PER_BLOCK * (drop - Level.FLOOR_H));
                    s.left = DURATION;
                }
                s.airborne = false;
                s.takeoff = ground;
            }
            float squish = squish(s);
            e.getComponent(VisualComponent.class).ifPresent(v -> {
                v.scaleX = 1 + squish;
                v.scaleY = 1 - squish;
            });
        });
    }

    /**
     * How much wider and shorter than its own size it is drawn now; negative while overshooting.
     */
    private static float squish(SquishComponent s) {
        if (s.left <= 0) return 0;
        float done = 1 - s.left / DURATION;
        if (done < FLAT) return s.strength * (float) Math.sin(Math.PI * done / FLAT);
        return -OVERSHOOT * s.strength * (float) Math.sin(Math.PI * (done - FLAT) / (1 - FLAT));
    }
}
