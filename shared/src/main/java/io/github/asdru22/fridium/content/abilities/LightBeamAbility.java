package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

public final class LightBeamAbility implements Ability {
    public static final float RANGE = 15;
    public static final double DAMAGE = 20;
    private static final double COST = 30;
    /** Tiles per second: a blaster bolt, much faster than a shot arrow. */
    private static final float SPEED = 35;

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
            float range = caster.getComponent(StatsComponent.class).map(LightBeamAbility::range).orElse(RANGE);
            int bounces = (int) Combat.stat(caster, Stat.LIGHT_BEAM_BOUNCES);
            // A bouncing bolt flies level, so the floor never stops it: it fizzles out its range from its last bounce.
            // Any other slopes down just enough to reach the floor there on flat ground. Both tilt toward a target higher or
            // lower than the caster.
            var bolt = Projectiles.LIGHT_BEAM.bouncing(bounces).reaching(range);
            float lift = (bounces > 0 ? 0 : -Launch.HEIGHT / range * SPEED) + caster.getComponent(AimComponent.class)
                .map(aim -> Launch.tilt(t.pos, aim, SPEED, range)).orElse(0f);
            var vel = new Vector3(dir.x * SPEED, dir.y * SPEED, lift);
            ProjectileSpawner.spawn(world, bolt, caster, Launch.start(t.pos, dir), vel, dir, Combat.stat(caster, Stat.KNOCKBACK),
                Combat.abilityHit(caster, DAMAGE));
        });
    }
}
