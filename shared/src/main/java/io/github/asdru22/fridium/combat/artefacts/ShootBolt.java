package io.github.asdru22.fridium.combat.artefacts;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * Shoots {@code projectile} toward the aim, at {@code speed} tiles per second along the floor: level, but for the
 * {@link Launch#rise} toward a target higher or lower than its wearer. It deals {@code damage}, grown by the level of the wearer's weapon and scaled by the wearer's
 * {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}, and pushes {@code knockback} tiles. Meant for a
 * projectile without gravity: one with gravity drops short.
 */
public record ShootBolt(ProjectileDef projectile, float speed, double damage, float knockback) implements ArtefactAction {
    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(use.aim().x - t.pos.x, use.aim().y - t.pos.y);
            if (dir.isZero(1e-3f)) return;
            dir.nor();
            float rise = use.user().getComponent(AimComponent.class)
                .map(aim -> Launch.rise(t.pos, aim, speed, Float.POSITIVE_INFINITY, projectile.gravity(), 0)).orElse(0f);
            var vel = new Vector3(dir.x * speed, dir.y * speed, rise);
            ProjectileSpawner.spawn(use.world(), projectile, use.user(), Launch.start(t.pos, dir), vel, dir, knockback,
                Combat.abilityHit(use.user(), damage, use.strength()));
        });
    }

    /**
     * {@code damage} is what one bolt deals the wearer's foes.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of("damage", stats.abilityDamage(damage, strength));
    }
}
