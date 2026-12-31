package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Shoots a fast bolt of light toward the cursor that deals {@link #DAMAGE} flat damage, grown by
 * {@link Stat#LIGHT_BEAM_POWER} and {@link Stat#ABILITY_DAMAGE}. {@link ChargedShotAbility} shoots the same bolt, only
 * bigger.
 */
public final class LightBeamAbility implements Ability {
    public static final float RANGE = 15;
    public static final double DAMAGE = 20;
    static final double COST = 30;
    static final float COOLDOWN = 1;
    /** Tiles per second: a blaster bolt, much faster than a shot arrow. */
    private static final float SPEED = 35;

    @Override public String id() { return "light_beam"; }
    @Override public double manaCost(StatsComponent stats) { return COST; }
    @Override public float cooldown() { return COOLDOWN; }

    /**
     * Tiles the bolt flies for a caster with {@code stats}: {@link #RANGE} plus its {@link Stat#LIGHT_BEAM_RANGE}.
     */
    public static float range(StatsComponent stats) {
        return RANGE + (float) stats.value(Stat.LIGHT_BEAM_RANGE);
    }

    /**
     * {@link #range(StatsComponent)} for {@code caster}; {@link #RANGE} for one without stats.
     */
    public static float range(Entity caster) {
        return caster.getComponent(StatsComponent.class).map(LightBeamAbility::range).orElse(RANGE);
    }

    /**
     * What a bolt of a hero with {@code stats} deals of {@code base} flat damage.
     */
    public static double damage(StatsComponent stats, double base) {
        return stats.abilityDamage(base * stats.power(Stat.LIGHT_BEAM_POWER));
    }

    /**
     * {@link #damage} as a hit of {@code caster}.
     */
    public static Hit hit(Entity caster, double base) {
        return Combat.abilityHit(caster,
            caster.getComponent(StatsComponent.class).map(s -> base * s.power(Stat.LIGHT_BEAM_POWER)).orElse(base));
    }

    /**
     * {@code price} as the beam upgrades of {@code caster} change it.
     */
    static double upgraded(Entity caster, double price) {
        for (var upgrade : BeamUpgrade.of(caster)) price = upgrade.price(caster, price);
        return price;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", damage(stats, DAMAGE),
            "range", (double) range(stats),
            "pierce", (double) Projectiles.LIGHT_BEAM.pierce(),
            "bounces", (double) (int) stats.value(Stat.LIGHT_BEAM_BOUNCES));
    }

    @Override
    public double price(Entity caster) {
        return upgraded(caster, Ability.super.price(caster));
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        for (var upgrade : BeamUpgrade.of(caster)) upgrade.cast(caster);
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(target.x - t.pos.x, target.y - t.pos.y);
            if (dir.isZero()) dir.set(1, 0);
            shoot(world, caster, dir.nor(), hit(caster, DAMAGE), 1);
        });
    }

    /**
     * {@code caster} shoots a bolt that deals {@code hit} along {@code dir}, a unit vector, drawn {@code scale} times as
     * large as usual. Call outside {@link World} iteration.
     */
    public static void shoot(World world, Entity caster, Vector2 dir, Hit hit, float scale) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            Combat.playAttack(caster, dir);
            float range = range(caster);
            int bounces = (int) Combat.stat(caster, Stat.LIGHT_BEAM_BOUNCES);
            // A bouncing bolt flies level, so the floor never stops it: it fizzles out its range from its last bounce.
            // Any other slopes down just enough to reach the floor there on flat ground. Both rise toward a target higher or
            // lower than the caster.
            var bolt = Projectiles.LIGHT_BEAM.scaled(scale).bouncing(bounces).reaching(range);
            float flat = bounces > 0 ? 0 : -Launch.HEIGHT / range * SPEED;
            float rise = caster.getComponent(AimComponent.class)
                .map(aim -> Launch.rise(t.pos, aim, SPEED, range, bolt.gravity(), flat)).orElse(flat);
            var vel = new Vector3(dir.x * SPEED, dir.y * SPEED, rise);
            ProjectileSpawner.spawn(world, bolt, caster, Launch.start(t.pos, dir), vel, new Vector2(dir),
                    Combat.stat(caster, Stat.KNOCKBACK), hit)
                .getComponent(ProjectileComponent.class).ifPresent(shot -> {
                    for (var upgrade : BeamUpgrade.of(caster)) shot.strikes.add(foe -> upgrade.struck(caster, foe));
                });
        });
    }
}
