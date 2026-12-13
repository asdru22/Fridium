package io.github.asdru22.fridium.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Arrow;
import io.github.asdru22.fridium.entities.Projectile;
import io.github.asdru22.fridium.stats.Stat;

public final class LaserAbility implements Ability {
    public static final float RANGE = 15;
    public static final double DAMAGE = 20;
    private static final double COST = 3;
    /** Tiles per second: faster than a shot arrow. */
    private static final float SPEED = 24;
    /** Same launch offsets as ShootInputSystem, in tiles. */
    private static final float HEIGHT = 0.6f, AHEAD = 0.35f;
    /** A double-size arrow. Low gravity: flies almost flat and comes down RANGE tiles away. Flies through 5 targets, stops on the 6th. */
    public static final Projectile TYPE = new Projectile("arrow", 2, 2, 5, 0);

    @Override public String name() { return "Laser"; }
    @Override public double manaCost() { return COST; }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(target).sub(t.pos.x, t.pos.y);
            if (dir.isZero()) dir.set(1, 0);
            dir.nor();
            Combat.playAttack(caster, dir);
            // Upward speed that brings it to the floor after RANGE tiles, as in ShootInputSystem.
            float flight = RANGE / SPEED;
            float lift = (TYPE.gravity() * flight * flight / 2 - HEIGHT) / flight;
            var start = new Vector3(t.pos.x + dir.x * AHEAD, t.pos.y + dir.y * AHEAD, t.pos.z + HEIGHT);
            var vel = new Vector3(dir.x * SPEED, dir.y * SPEED, lift);
            TYPE.spawn(world, caster, start, vel, dir, Combat.stat(caster, Stat.KNOCKBACK),
                Combat.abilityHit(caster, DAMAGE));
        });
    }
}
