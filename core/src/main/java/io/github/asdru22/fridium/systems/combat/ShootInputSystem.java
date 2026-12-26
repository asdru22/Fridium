package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.projectiles.ProjectileDef;
import io.github.asdru22.fridium.entities.ProjectileSpawner;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * When their player attacks ({@link RangedAttackComponent#clock}, set by {@link PlayerInputSystem}), entities with
 * {@link RangedAttackComponent} and {@link AimComponent} shoot their weapon's {@link ItemDef#projectile} toward their
 * aim, at {@link Stat#PROJECTILE_SPEED}, which {@link ProjectileSystem} lands. Without a weapon that shoots, they do
 * not attack. It flies in an arc under the projectile's gravity, launched
 * just steep enough to come down {@link Stat#RANGE} tiles away, and pushes targets by {@link Stat#KNOCKBACK}. When the aim
 * point is higher or lower than the shooter, the arc tilts by the difference ({@link Launch#tilt}).
 */
public final class ShootInputSystem implements GameSystem {
    /**
     * Hears the mana each attack costs.
     */
    private final CombatRecord record;

    /**
     * Projectiles to spawn after iterating, because spawning while iterating would change the entity list.
     */
    private final List<Shot> shots = new ArrayList<>();

    public ShootInputSystem(HitResolver hits) {
        this.record = hits.record();
    }

    @Override
    public void update(World world, float delta) {
        world.each(RangedAttackComponent.class, r -> r.clock.tick(delta));

        world.eachEntity(RangedAttackComponent.class, TransformComponent.class, (shooter, ranged, at) -> {
            var aim = shooter.getComponent(AimComponent.class);
            var projectile = ranged.weapon == null ? null : ranged.weapon.projectile();
            float speed = Combat.stat(shooter, Stat.PROJECTILE_SPEED);
            if (aim.isEmpty() || projectile == null || speed <= 0) return;
            var dir = new Vector2(aim.get().dir).nor();
            if (!Combat.startAttack(shooter, ranged.clock, dir, record)) return;

            float range = Combat.stat(shooter, Stat.RANGE);
            float knockback = Combat.stat(shooter, Stat.KNOCKBACK);
            // Upward speed that brings the arrow back to the floor after flying `range` tiles.
            float flight = Math.max(range - Launch.AHEAD, 0.1f) / speed;
            float lift = (projectile.gravity() * flight * flight / 2 - Launch.HEIGHT) / flight
                + Launch.tilt(at.pos, aim.get(), speed, range);
            var vel = new Vector3(dir.x * speed, dir.y * speed, lift);
            shots.add(new Shot(projectile, shooter, Launch.start(at.pos, dir), vel, dir, knockback));
        });

        for (var s : shots) {
            ProjectileSpawner.spawn(world, s.projectile, s.shooter, s.start, s.vel, s.dir, s.knockback, null);
        }
        shots.clear();
    }


    private record Shot(ProjectileDef projectile, Entity shooter, Vector3 start, Vector3 vel, Vector2 dir,
                        float knockback) {
    }
}
