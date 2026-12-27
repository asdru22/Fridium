package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.*;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.stats.Strength;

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

    /**
     * A hit of {@code e}'s own weapon, or of a mob's body: its {@link Stat#DAMAGE}, with a crit roll. Empty if it cannot
     * attack. The attacks of heroes are kept as a {@link WeaponAttack} until they hit. Hits of abilities come from {@link #abilityHit}.
     */
    public static Optional<Hit> attack(Entity e, RandomGenerator rng) {
        return e.with(StatsComponent.class, AttackerComponent.class, (s, a) -> {
            var crit = rng.nextDouble() < s.value(Stat.CRIT_CHANCE);
            return s.damage(crit).map(d -> new Hit(d, crit, a.kind()).byWeapon());
        });
    }

    /**
     * A hit from an ability or artefact of {@code caster} that deals {@code base} flat damage, grown by the level of its
     * weapon and scaled by its {@link Stat#ABILITY_DAMAGE}. Never crits.
     */
    public static Hit abilityHit(Entity caster, double base) {
        return abilityHit(caster, base, strength(caster));
    }

    /**
     * {@link #abilityHit(Entity, double)} of {@code strength}, whatever weapon {@code caster} holds by now.
     */
    public static Hit abilityHit(Entity caster, double base, Strength strength) {
        double amount = caster.getComponent(StatsComponent.class).map(s -> s.abilityDamage(base, strength)).orElse(base);
        return new Hit(amount, false, Hit.Kind.MAGIC);
    }

    /**
     * What the level of {@code e}'s worn weapon makes of its abilities; {@link Strength#NONE} for one without stats.
     */
    public static Strength strength(Entity e) {
        return e.getComponent(StatsComponent.class).map(StatsComponent::strength).orElse(Strength.NONE);
    }

    /**
     * Seconds the entity must wait after an attack, from its {@link Stat#ATTACK_SPEED}; empty if it cannot attack.
     */
    public static Optional<Float> cooldown(Entity e) {
        return e.getComponent(StatsComponent.class).flatMap(Combat::cooldown);
    }

    /**
     * Seconds between attacks with {@code stats}; empty without {@link Stat#ATTACK_SPEED}. The server and the client's
     * {@link AttackMirror} both use it.
     */
    public static Optional<Float> cooldown(StatsComponent stats) {
        double speed = stats.value(Stat.ATTACK_SPEED);
        return speed > 0 ? Optional.of((float) (1 / speed)) : Optional.empty();
    }

    /**
     * Seconds before {@code user} may cast an ability or use an artefact again after one of {@code base} seconds:
     * {@code base} less its {@link Stat#COOLDOWN_REDUCTION} percent, which the stat itself caps.
     */
    public static float cooldown(Entity user, float base) {
        return user.getComponent(StatsComponent.class).map(stats -> cooldown(stats, base)).orElse(base);
    }

    /**
     * {@link #cooldown(Entity, float)} for a hero with {@code stats}, such as the client's own hero in a description.
     */
    public static float cooldown(StatsComponent stats, float base) {
        return (float) (base * (1 - stats.value(Stat.COOLDOWN_REDUCTION) / 100));
    }

    /**
     * The entity's value of {@code stat}, 0 if it has no {@link StatsComponent}.
     */
    public static float stat(Entity e, Stat stat) {
        return e.getComponent(StatsComponent.class).map(s -> (float) s.value(stat)).orElse(0f);
    }

    /**
     * Whether {@code attacker}, whose stats are {@code stats}, has the mana its next attack takes
     * ({@link Stat#ATTACK_MANA_COST}). Always true for an attack that costs none. The client asks it for its own hero,
     * whose stats it builds itself, so its attack bar does not start a cooldown the server refuses.
     */
    public static boolean canPayAttack(Entity attacker, StatsComponent stats) {
        double cost = stats.value(Stat.ATTACK_MANA_COST);
        return cost <= 0 || attacker.getComponent(ManaComponent.class).map(m -> m.current() >= cost).orElse(false);
    }

    /**
     * Mana the next attack of {@code attacker} takes: its {@link Stat#ATTACK_MANA_COST} as its perks change it
     * ({@link Perk#attackMana}).
     */
    private static double attackMana(Entity attacker) {
        double cost = stat(attacker, Stat.ATTACK_MANA_COST);
        for (var perk : HitResolver.perks(attacker)) cost = perk.attackMana(attacker, cost);
        return cost;
    }

    /**
     * The clock of {@code e}'s attacks, melee or ranged; empty for one that attacks with no weapon, and for the dead.
     */
    public static Optional<AttackClock> clock(Entity e) {
        return e.getComponent(MeleeAttackComponent.class).map(m -> m.clock)
            .or(() -> e.getComponent(RangedAttackComponent.class).map(r -> r.clock));
    }

    /**
     * Starts a player's attack toward {@code dir} if the player clicked this tick on {@code clock}, the cooldown is over,
     * the attacker is alive and has the mana it takes ({@link Stat#ATTACK_MANA_COST}, {@link Perk#attackMana}): spends that mana, telling
     * {@code record}, clears the click, restarts the cooldown from {@link #cooldown}, ends the effects an attack ends
     * ({@link EffectsComponent#attacked}) and {@link #playAttack plays} the attack. Returns whether it started; the
     * caller then makes the swing or the shot. While the attacker's time stands still ({@link TimeStop}, in the lobby)
     * attacks cost nothing: its mana could not refill there.
     */
    public static boolean startAttack(Entity attacker, AttackClock clock, Vector2 dir, CombatRecord record) {
        if (!clock.ready() || !alive(attacker)) return false;
        var cooldown = cooldown(attacker);
        if (cooldown.isEmpty()) return false;
        double cost = attackMana(attacker);
        if (cost > 0 && !TimeStop.stopped(attacker)) {
            if (!attacker.getComponent(ManaComponent.class).map(m -> m.spend(cost)).orElse(false)) return false;
            Credit.ownerOf(attacker).ifPresent(owner -> record.manaSpent(owner, cost));
        }
        clock.start(cooldown.get(), cost);
        attacker.getComponent(EffectsComponent.class).ifPresent(fx ->
            attacker.getComponent(StatsComponent.class).ifPresent(fx::attacked));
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
     * Not dying and not at 0 health; an entity without health counts as alive.
     */
    public static boolean alive(Entity e) {
        return !e.hasComponent(DyingComponent.class)
            && e.getComponent(HealthComponent.class).map(h -> !h.isDead()).orElse(true);
    }

    /**
     * Whether invulnerability frames keep {@code attacker} from hitting {@code e} now.
     */
    public static boolean invulnerable(Entity e, Entity attacker) {
        return e.getComponent(InvulnerableComponent.class).filter(i -> i.against(attacker)).isPresent();
    }
}
