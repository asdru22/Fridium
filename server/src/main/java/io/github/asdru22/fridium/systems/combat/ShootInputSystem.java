package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.WeaponAttack;
import io.github.asdru22.fridium.combat.spawn.WeaponShot;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.combat.RepeatShotsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;

import java.util.ArrayList;
import java.util.List;

/**
 * When their player attacks ({@link RangedAttackComponent#clock}, set by {@link PlayerInputSystem}), entities with
 * {@link RangedAttackComponent} and {@link AimComponent} shoot their weapon's {@link ItemDef#projectile} toward their
 * aim, at {@link Stat#PROJECTILE_SPEED}, which {@link ProjectileSystem} lands. Without a weapon that shoots, they do
 * not attack. It flies in an arc under the projectile's gravity, launched
 * just steep enough to come down {@link Stat#RANGE} tiles away, and pushes targets by {@link Stat#KNOCKBACK}. Aimed at
 * something higher or lower than the shooter, the arc goes there ({@link Launch#rise}). An attack its perks
 * have made again ({@link AttackBoost}) leaves the others to {@link RepeatShotSystem}.
 */
public final class ShootInputSystem implements GameSystem {
    /**
     * Ticks between a shot and the next of an attack made again: enough for both to be seen.
     */
    static final int REPEAT_TICKS = 3;
    private final HitResolver hits;

    /**
     * Projectiles to spawn after iterating, because spawning while iterating would change the entity list.
     */
    private final List<WeaponShot> shots = new ArrayList<>();

    public ShootInputSystem(HitResolver hits) {
        this.hits = hits;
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
            if (!Combat.startAttack(shooter, ranged.clock, dir, hits.record())) return;
            var boost = hits.attackStarted(shooter, ranged.clock);
            var attack = WeaponAttack.of(shooter).map(a -> a.scaled(boost.power())).orElse(null);

            float range = Combat.stat(shooter, Stat.RANGE);
            float knockback = Combat.stat(shooter, Stat.KNOCKBACK);
            // Upward speed that brings the arrow back to a flat floor after flying `range` tiles.
            float flight = Math.max(range - Launch.AHEAD, 0.1f) / speed;
            float flat = (projectile.gravity() * flight * flight / 2 - Launch.HEIGHT) / flight;
            float rise = Launch.rise(at.pos, aim.get(), speed, range, projectile.gravity(), flat);
            var vel = new Vector3(dir.x * speed, dir.y * speed, rise);
            var shot = new WeaponShot(projectile, shooter, Launch.start(at.pos, dir), vel, dir, knockback, attack);
            shots.add(shot);
            if (boost.repeats() == 0) return;
            var pending = shooter.getOrAdd(RepeatShotsComponent.class, RepeatShotsComponent::new).pending;
            for (int i = 1; i <= boost.repeats(); i++) pending.add(new RepeatShotsComponent.Pending(shot, i * REPEAT_TICKS));
        });

        for (var shot : shots)
            hits.shot(shot.shooter(), shot.fly(world).getComponent(ProjectileComponent.class).orElseThrow());
        shots.clear();
    }
}
