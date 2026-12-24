package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.entities.ProjectileSpawner;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

public final class LightBeamAbility implements Ability {
    public static final float RANGE = 15;
    public static final double DAMAGE = 20;
    private static final double COST = 30;
    /** Tiles per second: a blaster bolt, much faster than a shot arrow. */
    private static final float SPEED = 35;
    /** Same launch offsets as ShootInputSystem, in tiles. */
    private static final float HEIGHT = 0.6f, AHEAD = 0.35f;

    @Override public String id() { return "light_beam"; }
    @Override public double manaCost(StatsComponent stats) { return COST; }
    @Override public float cooldown() { return 1; }

    /**
     * Tiles the bolt flies for a caster with {@code stats}: {@link #RANGE} plus its {@link Stat#LIGHT_BEAM_RANGE}.
     */
    public static float range(StatsComponent stats) {
        return RANGE + (float) stats.value(Stat.LIGHT_BEAM_RANGE);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(DAMAGE),
            "range", (double) range(stats),
            "pierce", (double) Projectiles.LIGHT_BEAM.pierce(),
            "bounces", (double) (int) stats.value(Stat.LIGHT_BEAM_BOUNCES));
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(target).sub(t.pos.x, t.pos.y);
            if (dir.isZero()) dir.set(1, 0);
            dir.nor();
            Combat.playAttack(caster, dir);
            // A straight line sloping down just enough to reach the floor RANGE tiles away, where it fizzles out.
            float flight = caster.getComponent(StatsComponent.class).map(LightBeamAbility::range).orElse(RANGE) / SPEED;
            var start = new Vector3(t.pos.x + dir.x * AHEAD, t.pos.y + dir.y * AHEAD, t.pos.z + HEIGHT);
            int bounces = (int) Combat.stat(caster, Stat.LIGHT_BEAM_BOUNCES);
            // A bouncing bolt flies level, so the floor never stops it: it fizzles out its range from its last bounce.
            var bolt = bounces > 0 ? Projectiles.LIGHT_BEAM.bouncing(bounces).reaching(flight * SPEED) : Projectiles.LIGHT_BEAM;
            var vel = new Vector3(dir.x * SPEED, dir.y * SPEED, bounces > 0 ? 0 : -HEIGHT / flight);
            ProjectileSpawner.spawn(world, bolt, caster, start, vel, dir, Combat.stat(caster, Stat.KNOCKBACK),
                Combat.abilityHit(caster, DAMAGE));
        });
    }
}
