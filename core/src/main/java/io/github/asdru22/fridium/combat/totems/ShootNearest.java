package io.github.asdru22.fridium.combat.totems;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.entities.ProjectileSpawner;

import java.util.Map;

/**
 * Shoots {@code projectile} at the nearest foe within the totem's radius, flying straight at {@code speed} tiles per
 * second from {@link #LAUNCH_HEIGHT} up the totem to the foe's middle. Each shot deals {@code damage}, scaled by the
 * owner's {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}, and pushes {@code knockback} tiles. Meant for a
 * projectile without gravity: one with gravity drops short.
 */
public record ShootNearest(ProjectileDef projectile, float speed, double damage, float knockback) implements TotemAction {
    /**
     * Tiles above the totem's foot that shots leave from.
     */
    public static final float LAUNCH_HEIGHT = 0.6f;
    /**
     * Tiles above a foe's feet that shots aim at.
     */
    private static final float AIM_HEIGHT = 0.4f;

    @Override
    public void act(Pulse pulse) {
        var at = pulse.at();
        var foe = pulse.targets().nearestHostile(pulse.totem(), at);
        if (foe == null || !pulse.hits().canHit(pulse.totem(), foe.entity())) return;
        if (Vector2.dst(at.x, at.y, foe.pos().x, foe.pos().y) > pulse.radius()) return;
        var start = new Vector3(at.x, at.y, at.z + LAUNCH_HEIGHT);
        var vel = new Vector3(foe.pos().x, foe.pos().y, foe.pos().z + AIM_HEIGHT).sub(start);
        if (vel.isZero()) return;
        vel.nor().scl(speed);
        var dir = new Vector2(vel.x, vel.y);
        if (dir.isZero()) dir.set(1, 0);
        ProjectileSpawner.spawn(pulse.world(), projectile, pulse.totem(), start, vel, dir.nor(), knockback,
            Combat.abilityHit(pulse.owner(), damage));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(damage));
    }
}
