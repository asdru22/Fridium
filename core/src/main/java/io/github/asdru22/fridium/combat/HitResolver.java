package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.*;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Server side: the one place that decides who can hit whom and what a hit does when it lands, for every kind of hit:
 * melee swings, projectiles and their splash, enemy strikes and dashes. Everything that changes every hit hangs here,
 * so systems that deal hits stay unaware of it. Only changes components, so hits land while iterating; a target hit
 * once is invulnerable for the rest of the iteration. One per match, handed to systems through their constructors.
 */
public final class HitResolver {
    /**
     * {@link Stat#DEFENSE} that halves damage: a hit deals {@code amount * K / (K + defense)}.
     */
    private static final double K = 100;

    /**
     * Rolls the chances a hit meets as it lands, such as a dodge.
     */
    private final RandomGenerator rng;
    /**
     * Hears the damage each player deals and takes.
     */
    private final CombatRecord record;
    private final Healing healing;

    /**
     * A resolver whose hits count for no statistics.
     */
    public HitResolver(RandomGenerator rng) {
        this(rng, CombatRecord.NONE);
    }

    /**
     * A resolver telling {@code record} the damage of every hit and, through {@link #healing}, every heal.
     */
    public HitResolver(RandomGenerator rng, CombatRecord record) {
        this.rng = rng;
        this.record = record;
        this.healing = new Healing(record);
    }

    /**
     * Heals for the same {@link CombatRecord}, so a perk, totem or artefact that heals needs only this resolver.
     */
    public Healing healing() {
        return healing;
    }

    /**
     * The {@link CombatRecord} its hits count for, so an attack that costs mana counts it there too.
     */
    public CombatRecord record() {
        return record;
    }

    /**
     * Whether {@code attacker} may hit {@code target} now: the target is someone else, has health and is alive, is not
     * {@link Combat#invulnerable} and is not on the attacker's {@link Team}. An entity without a team is hostile to all.
     */
    public boolean canHit(Entity attacker, Entity target) {
        return canFollowUp(attacker, target) && !Combat.invulnerable(target);
    }

    /**
     * {@link #canHit} for a follow-up strike, which ignores invulnerability frames.
     */
    public boolean canFollowUp(Entity attacker, Entity target) {
        return target != attacker
            && target.getComponent(HealthComponent.class).map(h -> !h.isDead()).orElse(false)
            && !allied(attacker, target);
    }

    /**
     * Whether both are on the same team. Allies never hurt each other.
     */
    public static boolean allied(Entity a, Entity b) {
        var team = a.getComponent(TeamComponent.class);
        return team.isPresent() && b.getComponent(TeamComponent.class).filter(team.get()::equals).isPresent();
    }

    /**
     * Lands {@code hit} from {@code attacker} on {@code target}, unless the target dodges it ({@link Stat#DODGE_CHANCE}):
     * no damage or knockback, only invulnerability frames. Otherwise damage reduced by the target's {@link Stat#DEFENSE},
     * invulnerability frames, and knockback of {@code knockback} tiles along {@code away}, further on a killing hit.
     * No hit kills an {@link UnkillableComponent} target, or knocks back an {@link ImmovableComponent} one.
     * The hit as it landed is kept in the target's {@link HitsTakenComponent}, so clients get it and show the flash,
     * health bar, damage number and camera shake themselves. The health it took, never more than the target had, is
     * credited to the attacker's player ({@link Credit}) in the target's {@link DamageLedgerComponent}, which splits
     * rewards when it dies, and told to the {@link CombatRecord}: dealt by that player, taken by the target's if it is
     * a hero. Then the {@link Perk}s run: the attacker's
     * {@link Perk#onHit} (and {@link Perk#onKill} on a killing hit), then the target's {@link Perk#onHurt}; a dodged hit
     * runs none. The target of a first hit is invulnerable by then, and a follow-up's attacker was not hit by it, so a perk that hits
     * back cannot start an endless exchange.
     * A mob with an {@link AggroComponent} gets angry with the attacker's {@link Credit#sourceOf source}, dodged or not.
     * Callers check {@link #canHit} first.
     */
    public void land(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback) {
        land(attacker, target, hit, away, knockback, true);
    }

    /**
     * {@link #land} for a follow-up strike of one attack: it grants no invulnerability frames, so it neither extends
     * those of the first hit nor protects the target from anyone else. Callers check {@link #canFollowUp} first.
     */
    public void followUp(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback) {
        land(attacker, target, hit, away, knockback, false);
    }

    private void land(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback, boolean grantsFrames) {
        var source = Credit.sourceOf(attacker);
        if (source != null) target.getComponent(AggroComponent.class).ifPresent(aggro -> aggro.provoke(source));
        if (rng.nextDouble() < Combat.stat(target, Stat.DODGE_CHANCE)) {
            // A dodge deals no damage and no knockback, but still grants i-frames so one swing cannot roll twice.
            if (grantsFrames) grantFrames(target);
            var dodged = hit.dodge();
            target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).hits.add(dodged);
            log(dodged, target);
            return;
        }
        var landed = applyDefense(target, hit);
        target.getComponent(HealthComponent.class).ifPresent(h -> {
            // Only the health the hit actually took counts, so overkill does not inflate a share.
            double taken = Math.clamp(h.current(), 0, landed.amount());
            h.hurt(landed.amount());
            Credit.ownerOf(attacker).ifPresent(owner -> {
                target.getOrAdd(DamageLedgerComponent.class, DamageLedgerComponent::new).record(owner, taken);
                if (taken > 0) record.damageDealt(owner, taken);
            });
            if (taken > 0) target.getComponent(ClientConnectionComponent.class)
                .ifPresent(c -> record.damageTaken(c.connectionId(), taken));
        });
        target.getComponent(UnkillableComponent.class).ifPresent(unkillable -> {
            unkillable.idle = 0;
            target.getComponent(HealthComponent.class)
                .ifPresent(h -> h.set(Math.max(h.current(), UnkillableComponent.FLOOR)));
        });
        boolean kill = target.getComponent(HealthComponent.class).filter(HealthComponent::isDead).isPresent();
        if (kill) knockback *= Combat.KILL_KNOCKBACK;
        if (grantsFrames) grantFrames(target);
        if (knockback > 0 && !target.hasComponent(ImmovableComponent.class))
            target.getOrAdd(KnockbackComponent.class, KnockbackComponent::new).push(away, knockback);
        target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).hits.add(landed);
        log(landed, target);
        for (var perk : perks(attacker)) perk.onHit(this, attacker, target, landed);
        if (kill) for (var perk : perks(attacker)) perk.onKill(this, attacker, target);
        for (var perk : perks(target)) perk.onHurt(this, target, attacker, landed);
    }

    private static void grantFrames(Entity target) {
        target.getOrAdd(InvulnerableComponent.class, InvulnerableComponent::new).grant(Combat.INVULNERABILITY);
    }

    private static List<Perk> perks(Entity e) {
        if (e == null) return List.of();
        return e.getComponent(PerksComponent.class).map(p -> p.perks).orElse(List.of());
    }

    /**
     * The hit with its amount reduced by the target's {@link Stat#DEFENSE}, so clients show the damage actually dealt.
     */
    private static Hit applyDefense(Entity target, Hit hit) {
        return new Hit(defended(hit.amount(), Combat.stat(target, Stat.DEFENSE)), hit.crit(), hit.hitKind(), false);
    }

    /**
     * What is left of {@code amount} damage once {@code defense} has reduced it.
     */
    public static double defended(double amount, double defense) {
        return amount * K / (K + defense);
    }

    private static void log(Hit hit, Entity target) {
        target.getComponent(HealthComponent.class).ifPresent(health -> Log.info("Combat",
            "%s hit %.1f%s%s, target health %.1f"
                .formatted(hit.hitKind(), hit.amount(), hit.crit() ? " (crit)" : "", hit.dodged() ? " (dodged)" : "",
                    health.current())));
    }
}
