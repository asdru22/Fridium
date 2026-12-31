package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.AttackBoost;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Combo;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.combat.StruckArea;
import io.github.asdru22.fridium.combat.WeaponAttack;
import io.github.asdru22.fridium.components.combat.FollowUpComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.MeleeAttackComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.input.PlayerInputSystem;

import java.util.random.RandomGenerator;

/**
 * When their player attacks ({@link MeleeAttackComponent#clock}, set by {@link PlayerInputSystem}), entities with
 * {@link MeleeAttackComponent} and {@link AimComponent} attack toward their aim and hit every entity with
 * {@link HealthComponent} inside the weapon's shape, sized by the attacker's {@link Stat#RANGE}, that no wall hides. Each target gets its own
 * damage and crit roll, scaled by the first strike's share of the weapon's {@link Combo}, then {@link HitResolver#land}
 * applies it with knockback ({@link Stat#KNOCKBACK}), invulnerability frames, a flash and a damage number. Invulnerable
 * targets and allies are skipped. Those hit are kept for the combo's next strikes ({@link FollowUpSystem}), and for those
 * of an attack its perks have made again ({@link AttackBoost}).
 */
public final class AttackInputSystem implements GameSystem {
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
            var boost = hits.attackStarted(attacker, melee.clock);
            var attack = WeaponAttack.of(attacker).map(a -> a.scaled(boost.power())).orElse(null);

            float range = Combat.stat(attacker, Stat.RANGE);
            float knockback = Combat.stat(attacker, Stat.KNOCKBACK);
            var combo = weapon.combo().repeated(boost.repeats());
            int[] landed = {0};
            // A new attack replaces the strikes left of the last one.
            var followUp = attacker.getOrAdd(FollowUpComponent.class, FollowUpComponent::new);
            followUp.targets.clear();
            followUp.dir.set(dir);
            followUp.knockback = knockback;
            followUp.range = range;
            followUp.throughWalls = weapon.throughWalls();
            followUp.combo = combo;
            followUp.attack = attack;
            followUp.next = 1;
            followUp.timer = combo.interval();
            var middle = HitboxComponent.middle(attacker, at.pos);
            Hits.eachTarget(world, hits, attacker, (target, t) -> {
                var body = HitboxComponent.of(target);
                offset.set(t.pos.x - at.pos.x, t.pos.y - at.pos.y);
                if (!weapon.shape().hits(offset, body.gap(middle, t.pos).up(), dir, range, body.radius())) return;
                if (!weapon.throughWalls() && !hits.open(middle, target, t.pos)) return;
                // Push away from the attacker; straight along the aim if they overlap exactly.
                var away = offset.isZero() ? dir : offset;
                if (combo.strikes() > 1) followUp.targets.add(target);
                if (attack == null) return;
                var hit = attack.roll(rng, combo.crits(0)).scaled(combo.share(0));
                if (hits.land(attacker, target, hit, away, knockback) == Hit.Result.LANDED) landed[0]++;
            });
            StruckArea swung = (feet, body) -> weapon.shape().hits(
                offset.set(feet.x - at.pos.x, feet.y - at.pos.y), body.gap(middle, feet).up(), dir, range, body.radius());
            hits.strikeBlocks(world, attacker, weapon.throughWalls() ? swung : hits.open(middle, swung));
            hits.swung(attacker, landed[0]);
        });
    }
}
