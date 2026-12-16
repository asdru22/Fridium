package io.github.asdru22.fridium.combat.artefacts;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.entities.ProjectileSpawner;

import java.util.Map;

/**
 * Shoots {@code projectile} level along the floor toward the aim, at {@code speed} tiles per second from
 * {@link #LAUNCH_HEIGHT} up its wearer. It deals {@code damage}, scaled by the wearer's
 * {@link io.github.asdru22.fridium.stats.Stat#ABILITY_DAMAGE}, and pushes {@code knockback} tiles. Meant for a
 * projectile without gravity: one with gravity drops short.
 */
public record ShootBolt(ProjectileDef projectile, float speed, double damage, float knockback) implements ArtefactAction {
    /**
     * Tiles above the wearer's feet that the bolt leaves from.
     */
    public static final float LAUNCH_HEIGHT = 0.5f;

    @Override
    public void use(Use use) {
        use.user().getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(use.aim()).sub(t.pos.x, t.pos.y);
            if (dir.isZero(1e-3f)) return;
            dir.nor();
            var start = new Vector3(t.pos.x, t.pos.y, t.pos.z + LAUNCH_HEIGHT);
            var vel = new Vector3(dir.x * speed, dir.y * speed, 0);
            ProjectileSpawner.spawn(use.world(), projectile, use.user(), start, vel, dir, knockback,
                Combat.abilityHit(use.user(), damage));
        });
    }

    /**
     * {@code damage} is what one bolt deals the wearer's foes.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(damage));
    }
}
