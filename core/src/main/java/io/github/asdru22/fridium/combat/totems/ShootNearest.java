package io.github.asdru22.fridium.combat.totems;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.content.totems.TotemBoost;

import java.util.Map;

/**
 * Shoots {@code projectile} at the nearest foe within the totem's radius, flying straight at {@code speed} tiles per
 * second from {@link Launch#HEIGHT} up the totem to the foe's middle. Each shot deals {@code damage}, grown by the
 * level its owner's weapon had when it was planted and scaled by the owner's {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}, and pushes {@code knockback} tiles. Meant for a
 * projectile without gravity: one with gravity drops short.
 */
public record ShootNearest(ProjectileDef projectile, float speed, double damage, float knockback) implements TotemAction {
    @Override
    public void act(Pulse pulse) {
        var at = pulse.at();
        var foe = pulse.targets().nearestHostile(pulse.totem(), at);
        if (foe == null || !pulse.hits().canHit(pulse.totem(), foe.entity())) return;
        if (Vector2.dst(at.x, at.y, foe.pos().x, foe.pos().y) > pulse.radius()) return;
        var start = new Vector3(at.x, at.y, at.z + Launch.HEIGHT);
        var vel = Launch.straightAt(start, foe.pos(), speed);
        if (vel.isZero()) return;
        var dir = new Vector2(vel.x, vel.y);
        if (dir.isZero()) dir.set(1, 0);
        ProjectileSpawner.spawn(pulse.world(), projectile, pulse.totem(), start, vel, dir.nor(), knockback,
            Combat.abilityHit(pulse.owner(), damage, pulse.strength()));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats, TotemBoost boost) {
        return Map.of("damage", stats.abilityDamage(damage, boost.strength()));
    }
}
