package io.github.asdru22.fridium.combat.strikes;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.StrikeBlow;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.entities.ProjectileSpawner;

/**
 * Shoots {@code projectile} at where the target is now, at {@code speed} tiles per second, so it can be sidestepped. It
 * lands with the striker's own attack. Meant for a projectile without gravity: one with gravity drops short.
 */
public record ShotBlow(ProjectileDef projectile, float speed) implements StrikeBlow {
    /**
     * Tiles above the striker's feet that shots leave from, and above the target's feet that they aim at.
     */
    private static final float LAUNCH_HEIGHT = 0.6f, AIM_HEIGHT = 0.4f;
    /**
     * Tiles ahead of the striker that shots start, so one shot away from the camera draws behind it.
     */
    private static final float LAUNCH_AHEAD = 0.35f;

    @Override
    public boolean needsSight() {
        return true;
    }

    @Override
    public boolean landsAtOnce() {
        return false;
    }

    @Override
    public void deliver(Delivery d) {
        var from = d.striker().getComponent(TransformComponent.class).orElse(null);
        var to = d.target().getComponent(TransformComponent.class).orElse(null);
        if (from == null || to == null) return;
        Vector2 dir = d.direction();
        var start = new Vector3(from.pos.x + dir.x * LAUNCH_AHEAD, from.pos.y + dir.y * LAUNCH_AHEAD,
            from.pos.z + LAUNCH_HEIGHT);
        var vel = new Vector3(to.pos.x, to.pos.y, to.pos.z + AIM_HEIGHT).sub(from.pos.x, from.pos.y,
            from.pos.z + LAUNCH_HEIGHT);
        if (vel.isZero()) return;
        ProjectileSpawner.spawn(d.world(), projectile, d.striker(), start, vel.nor().scl(speed), dir, d.knockback(),
            null);
    }
}
