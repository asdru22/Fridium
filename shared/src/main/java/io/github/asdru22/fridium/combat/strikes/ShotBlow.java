package io.github.asdru22.fridium.combat.strikes;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.StrikeBlow;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;

/**
 * Shoots {@code projectile} at where the target is now, at {@code speed} tiles per second, so it can be sidestepped. It
 * lands with the striker's own attack. Meant for a projectile without gravity: one with gravity drops short.
 */
public record ShotBlow(ProjectileDef projectile, float speed) implements StrikeBlow {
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
        // Measured from over the striker's feet, as the foe may stand nearer than the shot starts.
        var vel = Launch.straightAt(new Vector3(from.pos).add(0, 0, Launch.HEIGHT), HitboxComponent.middle(d.target(), to.pos),
            speed);
        if (vel.isZero()) return;
        ProjectileSpawner.spawn(d.world(), projectile, d.striker(), Launch.start(from.pos, dir), vel, dir,
            d.knockback(), null);
    }
}
