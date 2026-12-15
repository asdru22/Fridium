package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.*;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Optional;
import java.util.random.RandomGenerator;

public final class Combat {
    /**
     * Seconds a target ignores further hits after being hit.
     */
    public static final float INVULNERABILITY = 0.15f;
    /**
     * Seconds a hit target flashes white.
     */
    public static final float FLASH = 0.15f;
    /**
     * Knockback multiplier of the hit that kills, so a kill reads as heavier than a hit.
     */
    public static final float KILL_KNOCKBACK = 2f;
    /**
     * Camera shake on a client when its own hero is hit: radius in world pixels and seconds.
     */
    public static final float SHAKE = 2f;
    public static final float SHAKE_TIME = 0.2f;

    private Combat() {
    }

    public static Optional<Hit> attack(Entity e, RandomGenerator rng) {
        return e.with(StatsComponent.class, AttackerComponent.class, (s, a) -> {
            var crit = rng.nextDouble() < s.value(Stat.CRIT_CHANCE);
            return s.damage(crit).map(d -> new Hit(d, crit, a.kind()));
        });
    }

    /**
     * A hit from an ability of {@code caster} that deals {@code base} flat damage, scaled by its
     * {@link Stat#ABILITY_DAMAGE}. Never crits.
     */
    public static Hit abilityHit(Entity caster, double base) {
        double amount = caster.getComponent(StatsComponent.class).map(s -> s.abilityDamage(base)).orElse(base);
        return new Hit(amount, false, Hit.Kind.MAGIC);
    }

    /**
     * Seconds the entity must wait after an attack, from its {@link Stat#ATTACK_SPEED}; empty if it cannot attack.
     */
    public static Optional<Float> cooldown(Entity e) {
        return e.getComponent(StatsComponent.class)
            .map(s -> s.value(Stat.ATTACK_SPEED))
            .filter(speed -> speed > 0)
            .map(speed -> (float) (1 / speed));
    }

    /**
     * The entity's value of {@code stat}, 0 if it has no {@link StatsComponent}.
     */
    public static float stat(Entity e, Stat stat) {
        return e.getComponent(StatsComponent.class).map(s -> (float) s.value(stat)).orElse(0f);
    }

    /**
     * Starts a player's attack toward {@code dir} if the player clicked this tick on {@code clock}, the cooldown is over
     * and the attacker is alive: clears the click, restarts the cooldown from {@link #cooldown} and {@link #playAttack plays}
     * the attack. Returns whether it started; the caller then makes the swing or the shot.
     */
    public static boolean startAttack(Entity attacker, AttackClock clock, Vector2 dir) {
        if (!clock.ready() || !alive(attacker)) return false;
        var cooldown = cooldown(attacker);
        if (cooldown.isEmpty()) return false;
        clock.pressed = false;
        clock.timer = cooldown.get();
        playAttack(attacker, dir);
        return true;
    }

    /**
     * Plays the attack animation and turns the attacker toward {@code dir}, a vector on the f and g axes.
     */
    public static void playAttack(Entity attacker, Vector2 dir) {
        attacker.getComponent(AnimatorComponent.class).ifPresent(a -> a.play(AnimatorComponent.Action.ATTACK));
        attacker.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(dir));
    }

    /**
     * {@link Stat#DEFENSE} that halves damage: a hit deals {@code amount * K / (K + defense)}.
     */
    private static final double K = 100;

    /**
     * Hurts the target by the hit's amount reduced by its {@link Stat#DEFENSE}. Returns the hit as it landed, with
     * the reduced amount, so clients show the damage actually dealt.
     */
    public static Hit applyHit(Entity target, Hit hit) {
        var defense = Combat.stat(target, Stat.DEFENSE);
        var finalDamage = hit.amount() * K / (K + defense);
        target.getComponent(HealthComponent.class).ifPresent(h -> h.hurt(finalDamage));
        return new Hit(finalDamage, hit.crit(), hit.hitKind());
    }

    /**
     * Not dying and not at 0 health; an entity without health counts as alive.
     */
    public static boolean alive(Entity e) {
        return !e.hasComponent(DyingComponent.class)
            && e.getComponent(HealthComponent.class).map(h -> !h.isDead()).orElse(true);
    }

    public static boolean invulnerable(Entity e) {
        return e.getComponent(InvulnerableComponent.class).filter(InvulnerableComponent::active).isPresent();
    }

    /**
     * Applies a hit on the server: damage, invulnerability frames and knockback of {@code knockback} tiles along
     * {@code away}. A killing hit knocks back further. Only changes components, so it is safe while iterating. The hit is also kept in the target's {@link HitsTakenComponent}, so clients get it and show the flash,
     * health bar, damage number and camera shake themselves.
     */
    public static void land(Entity target, Hit hit, Vector2 away, float knockback) {
        var landed = applyHit(target, hit);
        boolean kill = target.getComponent(HealthComponent.class).filter(HealthComponent::isDead).isPresent();
        if (kill) knockback *= KILL_KNOCKBACK;
        target.getOrAdd(InvulnerableComponent.class, InvulnerableComponent::new).grant(INVULNERABILITY);
        if (knockback > 0) target.getOrAdd(KnockbackComponent.class, KnockbackComponent::new).push(away, knockback);
        target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).hits.add(landed);
    }
}
