package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;

import java.util.random.RandomGenerator;

/**
 * When their player attacks ({@link MeleeAttackComponent#clock}, set by {@link PlayerInputSystem}), entities with
 * {@link MeleeAttackComponent} and {@link AimComponent} attack toward their aim and hit every entity with
 * {@link HealthComponent} inside the weapon's shape, sized by the attacker's {@link Stat#RANGE}. Each target gets its own
 * damage and crit roll, then {@link HitResolver#land} applies it with knockback ({@link Stat#KNOCKBACK}),
 * invulnerability frames, a flash and a damage number. Invulnerable targets and allies are skipped.
 */
public final class AttackInputSystem implements GameSystem {
    /**
     * How wide a target counts as, in tiles. A Hitbox component would replace this later.
     */
    private static final float TARGET_RADIUS = 0.3f;

    private final RandomGenerator rng;
    private final HitResolver hits;
    private final Vector2 offset = new Vector2();

    public AttackInputSystem(RandomGenerator rng, HitResolver hits) {
        this.rng = rng;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.each(MeleeAttackComponent.class, m -> m.clock.tick(delta));

        world.eachEntity(MeleeAttackComponent.class, TransformComponent.class, (attacker, melee, at) -> {
            var aim = attacker.getComponent(AimComponent.class);
            var weapon = melee.weapon;
            if (aim.isEmpty() || weapon == null) return;
            var dir = aim.get().dir;
            if (!Combat.startAttack(attacker, melee.clock, dir, hits.record())) return;

            float range = Combat.stat(attacker, Stat.RANGE);
            float knockback = Combat.stat(attacker, Stat.KNOCKBACK);
            Hits.eachTarget(world, hits, attacker, (target, t) -> {
                offset.set(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
                if (!weapon.shape().hits(offset, dir, range, TARGET_RADIUS)) return;
                // Push away from the attacker; straight along the aim if they overlap exactly.
                var away = offset.isZero() ? dir : offset;
                Combat.attack(attacker, rng).ifPresent(hit -> hits.land(attacker, target, hit, away, knockback));
            });
        });
    }
}
