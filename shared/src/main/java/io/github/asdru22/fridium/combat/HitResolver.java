package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.CampComponent;
import io.github.asdru22.fridium.components.combat.*;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.KnockbackComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Ground;
import io.github.asdru22.fridium.physics.Sight;
import io.github.asdru22.fridium.stats.Stat;

import java.util.List;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

/**
 * Server side: the one place that decides who can hit whom and what a hit does when it lands, for every kind of hit:
 * melee swings, projectiles and their splash, enemy strikes and dashes. Everything that changes every hit hangs here,
 * so systems that deal hits stay unaware of it. Only changes components, so hits land while iterating; a target hit
 * once is invulnerable to that attacker for the rest of the iteration. One per match, handed to systems through their constructors.
 */
public final class HitResolver {
    /**
     * {@link Stat#DEFENSE} that halves damage: a hit deals {@code amount * K / (K + defense)}.
     */
    private static final double K = 100;
    /**
     * Grants no invulnerability frames.
     */
    private static final Runnable NO_FRAMES = () -> {
    };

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
     * Hears what hits the blocks of the level.
     */
    private final BlockHits blocks;
    /**
     * Where its walls are; null on open ground, where nothing is ever in the way.
     */
    private final Ground level;
    /**
     * Whether the hit landing now is a {@link #hitBack}.
     */
    private boolean hittingBack;

    /**
     * A resolver whose hits count for no statistics.
     */
    public HitResolver(RandomGenerator rng) {
        this(rng, CombatRecord.NONE);
    }

    /**
     * A resolver whose hits count for no statistics, in {@code level}, whose walls stop blows.
     */
    public HitResolver(RandomGenerator rng, Ground level) {
        this(rng, CombatRecord.NONE, BlockHits.NONE, level);
    }

    /**
     * A resolver telling {@code record} the damage of every hit and, through {@link #healing}, every heal.
     */
    public HitResolver(RandomGenerator rng, CombatRecord record) {
        this(rng, record, BlockHits.NONE);
    }

    /**
     * One that also tells {@code blocks} what hits the blocks of the level.
     */
    public HitResolver(RandomGenerator rng, CombatRecord record, BlockHits blocks) {
        this(rng, record, blocks, null);
    }

    /**
     * One in {@code level}, whose walls stop blows ({@link #open}); those made without a level see none.
     */
    public HitResolver(RandomGenerator rng, CombatRecord record, BlockHits blocks, Ground level) {
        this.rng = rng;
        this.record = record;
        this.blocks = blocks;
        this.level = level;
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
     * An attack of {@code attacker} hits the blocks in {@code area}, next to the foes it lands on: call it once for each
     * strike of anything a hero attacks with. Only a hero's own attacks count, not those of its pets and totems.
     */
    public void strikeBlocks(World world, Entity attacker, StruckArea area) {
        if (attacker != null && attacker.hasComponent(PlayerComponent.class)) blocks.struck(world, this, attacker, area);
    }

    /**
     * Whether an attack from {@code from} gets to {@code target}, standing at {@code feet}: no wall is between them
     * ({@link Sight#clear}). Ask it last, once the target is known to be in reach.
     */
    public boolean open(Vector3 from, Entity target, Vector3 feet) {
        return level == null || Sight.clear(level, from, feet, HitboxComponent.of(target));
    }

    /**
     * Whether a shot from {@code from} gets to the point {@code to}, flying straight.
     */
    public boolean open(Vector3 from, Vector3 to) {
        return level == null || Sight.clear(level, from, to);
    }

    /**
     * What an attack from {@code from} strikes of {@code area}: less what is behind a wall.
     */
    public StruckArea open(Vector3 from, StruckArea area) {
        if (level == null) return area;
        return (feet, body) -> area.reaches(feet, body) && Sight.clearToTile(level, from, feet, body);
    }

    /**
     * {@code mob} charged into {@code tile}, which may be off the level. Returns whether that broke something there.
     */
    public boolean charge(World world, Entity mob, GridPoint2 tile) {
        return blocks.charged(world, this, mob, tile);
    }

    /**
     * Whether {@code attacker}, null for a hit nobody deals, may hit {@code target} now: the target is someone else, has health and is alive, is not
     * {@link Combat#invulnerable} to the attacker and is not on the attacker's {@link Team}. An entity without a team is hostile to all.
     */
    public boolean canHit(Entity attacker, Entity target) {
        return canHit(attacker, attacker, target);
    }

    /**
     * {@link #canHit(Entity, Entity)} for a hit whose invulnerability frames count for {@code source} instead of
     * {@code attacker}, as those of one cast that hits many times.
     */
    public boolean canHit(Entity attacker, Entity source, Entity target) {
        return canFollowUp(attacker, target) && !Combat.invulnerable(target, source);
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
     * Whether both are on the same team. Allies never hurt each other. Nobody, null for {@code a}, is no one's ally.
     */
    public static boolean allied(Entity a, Entity b) {
        if (a == null) return false;
        var team = a.getComponent(TeamComponent.class);
        return team.isPresent() && b.getComponent(TeamComponent.class).filter(team.get()::equals).isPresent();
    }

    /**
     * Lands {@code hit} from {@code attacker} on {@code target}. In this order:
     * <ol>
     * <li>the attacker's perks change it ({@link Perk#outgoing});
     * <li>the target may dodge it ({@link Stat#DODGE_CHANCE});
     * <li>the target's perks change or block it ({@link Perk#incoming});
     * <li>its damage goes up by the target's {@link Stat#DAMAGE_TAKEN} percent, then down by its {@link Stat#DEFENSE};
     * <li>the target's {@link AbsorbComponent} takes what it can;
     * <li>the attacker's perks change what is left ({@link Perk#dealing}), then the target's ({@link Perk#soaking}), and
     * health takes the rest;
     * <li>a target it would kill may survive at 1 health: always an {@link UnkillableComponent} one, otherwise if one
     * of its perks says so ({@link Perk#survives}).
     * </ol>
     * A dodged or blocked hit does no damage or knockback, but grants invulnerability frames, against everyone or the
     * attacker alone as the target's team says ({@link Team#framesPerAttacker}). A landed one grants them
     * too, and pushes the target {@code knockback} tiles along {@code away}, further on a killing hit, unless it is
     * {@link ImmovableComponent}.
     * The hit as it landed is kept in the target's {@link HitsTakenComponent}, so clients get it and show the flash,
     * health bar, damage number and camera shake themselves. The health it took, never more than the target had, is
     * credited to the attacker's player ({@link Credit}) in the target's {@link DamageLedgerComponent}, which splits
     * rewards when it dies, and told to the {@link CombatRecord}: dealt by that player, taken by the target's if it is
     * a hero. Then the {@link Perk}s answer: the attacker's
     * {@link Perk#onHit} (and {@link Perk#onKill} on a killing hit), then the target's {@link Perk#onHurt}; a blocked hit
     * runs only the target's {@link Perk#onBlock}, a dodged one its {@link Perk#onDodge}. A perk that hits back does so through
     * {@link #hitBack}, so it cannot start an endless exchange.
     * Whoever landed one on the heroes' team is an {@link AggressorComponent} from then on.
     * A mob with an {@link AggroComponent} gets angry with the attacker's {@link Credit#sourceOf source}, whether the
     * hit lands or not, and wakes the rest of its {@link CampComponent camp}.
     * Callers check {@link #canHit} first.
     *
     * @return what became of the hit
     */
    public Hit.Result land(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback) {
        return land(attacker, attacker, target, hit, away, knockback);
    }

    /**
     * {@link #land(Entity, Entity, Hit, Vector2, float)}, but its frames stop only what comes from {@code source}, where
     * they would stop only {@code attacker}: so they never get in the way of the attacker's other hits. Callers check
     * {@link #canHit(Entity, Entity, Entity)} with the same source first.
     */
    public Hit.Result land(Entity attacker, Entity source, Entity target, Hit hit, Vector2 away, float knockback) {
        return land(attacker, target, hit, away, knockback, () -> grantFrames(source, target));
    }

    /**
     * {@code attacker} started the attack that runs on {@code clock}: tells its perks ({@link Perk#onAttack}), before
     * it hits anything. Call it once for each.
     *
     * @return what they make of the attack as a whole
     */
    public AttackBoost attackStarted(Entity attacker, AttackClock clock) {
        var boost = AttackBoost.of(attacker);
        for (var perk : perks(attacker)) boost = boost.times(perk.onAttack(this, attacker, clock.mana));
        return boost;
    }

    /**
     * The first strike of a melee attack of {@code attacker} was made, and {@code landed} foes took it: tells its perks
     * ({@link Perk#onSwing}).
     */
    public void swung(Entity attacker, int landed) {
        for (var perk : perks(attacker)) perk.onSwing(this, attacker, landed);
    }

    /**
     * {@code attacker} shot {@code shot} with its weapon, the first of its attack: tells its perks ({@link Perk#onShot}).
     */
    public void shot(Entity attacker, ProjectileComponent shot) {
        for (var perk : perks(attacker)) perk.onShot(attacker, shot);
    }

    /**
     * Takes {@code hit} from {@code target} as one tick of damage over time that {@code attacker} set off, such as a
     * burn. It is no hit: it cannot be dodged or blocked, does not push, grants no invulnerability frames and ignores
     * them, angers nobody anew, and no perk changes it or answers it. The target's {@link Stat#DAMAGE_TAKEN},
     * {@link Stat#DEFENSE} and {@link AbsorbComponent} count as for a hit, it may survive as one, and clients show its
     * number. It is credited to the attacker's player like a hit, and one that kills runs the attacker's
     * {@link Perk#onKill}, not as a hit of its weapon. Nothing for a target already dead.
     */
    public void wear(Entity attacker, Entity target, Hit hit) {
        double before = target.getComponent(HealthComponent.class).map(HealthComponent::current).orElse(0.0);
        if (before <= 0) return;
        var taken = absorb(target, reduce(target, hit));
        take(attacker, target, taken);
        target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).add(attacker, taken);
        log(taken, target);
        if (target.getComponent(HealthComponent.class).filter(HealthComponent::isDead).isEmpty()) return;
        double excess = Math.max(0, taken.amount() - before);
        for (var perk : perks(attacker)) perk.onKill(this, attacker, target, taken, excess);
    }

    /**
     * Lands {@code hit}, without knockback, from {@code self} on {@code attacker}, who just hit it, if it can be hit;
     * nothing for a hit nobody dealt. It grants no invulnerability frames, or it would shield {@code attacker} from the
     * next real attack of {@code self}. An answer to a hit back is left out, so no exchange goes on.
     */
    public void hitBack(Entity self, Entity attacker, Hit hit) {
        if (attacker == null || hittingBack || !canHit(self, attacker)) return;
        hittingBack = true;
        try {
            land(self, attacker, hit, new Vector2(), 0, NO_FRAMES);
        } finally {
            hittingBack = false;
        }
    }

    /**
     * {@link #land} for a follow-up strike of one attack: it grants no invulnerability frames, so it neither extends
     * those of the first hit nor protects the target from anyone else. Callers check {@link #canFollowUp} first.
     *
     * @return what became of the hit
     */
    public Hit.Result followUp(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback) {
        return land(attacker, target, hit, away, knockback, NO_FRAMES);
    }

    /**
     * {@code frames} grants the target its invulnerability frames.
     */
    private Hit.Result land(Entity attacker, Entity target, Hit hit, Vector2 away, float knockback, Runnable frames) {
        var source = Credit.sourceOf(attacker);
        if (source != null) {
            target.getComponent(AggroComponent.class).ifPresent(aggro -> aggro.provoke(source));
            target.getComponent(CampComponent.class).ifPresent(camp -> camp.wake(target, source));
        }
        for (var perk : perks(attacker, hit)) hit = perk.outgoing(attacker, target, hit);
        if (rng.nextDouble() < Combat.stat(target, Stat.DODGE_CHANCE)) {
            avoid(attacker, target, hit.dodge(), frames);
            for (var perk : perks(target)) perk.onDodge(this, target, attacker, hit);
            return Hit.Result.DODGED;
        }
        for (var perk : perks(target)) {
            var changed = perk.incoming(target, attacker, hit, away);
            if (changed.result() == Hit.Result.BLOCKED) {
                avoid(attacker, target, changed, frames);
                for (var p : perks(target)) p.onBlock(this, target, attacker, hit);
                return Hit.Result.BLOCKED;
            }
            hit = changed;
        }
        hit = absorb(target, reduce(target, hit));
        for (var perk : perks(attacker, hit)) hit = perk.dealing(attacker, target, hit);
        for (var perk : perks(target)) hit = perk.soaking(target, attacker, hit);
        var landed = hit;
        double before = target.getComponent(HealthComponent.class).map(HealthComponent::current).orElse(0.0);
        take(attacker, target, landed);
        if (attacker != null && target.getComponent(TeamComponent.class).filter(t -> t.team() == Team.HEROES).isPresent())
            attacker.getOrAdd(AggressorComponent.class, AggressorComponent::new).ago = 0;
        boolean kill = target.getComponent(HealthComponent.class).filter(HealthComponent::isDead).isPresent();
        if (kill) knockback *= Combat.KILL_KNOCKBACK;
        frames.run();
        if (knockback > 0 && !target.hasComponent(ImmovableComponent.class))
            target.getOrAdd(KnockbackComponent.class, KnockbackComponent::new).push(away, knockback);
        target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).add(attacker, landed);
        log(landed, target);
        for (var perk : perks(attacker, landed)) perk.onHit(this, attacker, target, landed);
        double excess = Math.max(0, landed.amount() - before);
        if (kill) for (var perk : perks(attacker, landed)) perk.onKill(this, attacker, target, landed, excess);
        for (var perk : perks(target)) perk.onHurt(this, target, attacker, landed);
        return Hit.Result.LANDED;
    }

    /**
     * Takes the damage of {@code landed}, already reduced, from the health of {@code target}, which may survive it, and
     * credits it to the attacker's player.
     */
    private void take(Entity attacker, Entity target, Hit landed) {
        target.getComponent(HealthComponent.class).ifPresent(h -> {
            double before = h.current();
            h.hurt(landed.amount());
            if (survives(target, attacker, landed, h)) h.set(Math.max(h.current(), UnkillableComponent.FLOOR));
            // Only the health the hit actually took counts, so overkill does not inflate a share.
            double taken = Math.max(0, before - h.current());
            Credit.ownerOf(attacker).ifPresent(owner -> {
                target.getOrAdd(DamageLedgerComponent.class, DamageLedgerComponent::new).record(owner, taken);
                if (taken > 0) record.damageDealt(owner, taken);
            });
            if (taken > 0) target.getComponent(ClientConnectionComponent.class)
                .ifPresent(c -> record.damageTaken(c.connectionId(), taken));
        });
        target.getComponent(UnkillableComponent.class).ifPresent(unkillable -> unkillable.idle = 0);
    }

    /**
     * Ends a hit the target dodged or blocked: no damage and no knockback, but still i-frames, so one swing cannot
     * reach it twice.
     */
    private static void avoid(Entity attacker, Entity target, Hit avoided, Runnable frames) {
        frames.run();
        target.getOrAdd(HitsTakenComponent.class, HitsTakenComponent::new).add(attacker, avoided);
        log(avoided, target);
    }

    /**
     * Whether {@code target}, left with {@code health} by {@code landed}, is kept alive whatever the damage was.
     */
    private static boolean survives(Entity target, Entity attacker, Hit landed, HealthComponent health) {
        if (target.hasComponent(UnkillableComponent.class)) return true;
        if (!health.isDead()) return false;
        for (var perk : perks(target)) if (perk.survives(target, attacker, landed)) return true;
        return false;
    }

    private static void grantFrames(Entity source, Entity target) {
        var frames = target.getOrAdd(InvulnerableComponent.class, InvulnerableComponent::new);
        boolean perAttacker = source != null
            && target.getComponent(TeamComponent.class).filter(t -> t.team().framesPerAttacker).isPresent();
        if (perAttacker) frames.grantAgainst(source, Combat.INVULNERABILITY);
        else frames.grant(Combat.INVULNERABILITY);
    }

    /**
     * Every perk of {@code e}, which may be null; none for one that cannot have any.
     */
    static List<Perk> perks(Entity e) {
        if (e == null) return List.of();
        return e.getComponent(PerksComponent.class).map(PerksComponent::all).orElse(List.of());
    }

    /**
     * The perks of {@code attacker} that {@code hit} meets: all it has, but of the weapon's own those the hit started
     * with ({@link Hit#with}), even if it holds another one by now.
     */
    private static List<Perk> perks(Entity attacker, Hit hit) {
        var now = perks(attacker);
        if (hit.with() == null || now.stream().filter(Perk::ofWeapon).toList().equals(hit.with())) return now;
        return Stream.concat(now.stream().filter(perk -> !perk.ofWeapon()), hit.with().stream()).toList();
    }

    /**
     * The hit with its amount changed by the target's {@link Stat#DAMAGE_TAKEN} and what of its {@link Stat#DEFENSE} the
     * hit does not {@linkplain Hit#ignored ignore}, so clients show the damage actually dealt.
     */
    private static Hit reduce(Entity target, Hit hit) {
        double raised = raised(hit.amount(), Combat.stat(target, Stat.DAMAGE_TAKEN));
        double defense = Combat.stat(target, Stat.DEFENSE);
        // One brought below 0 already helps the attacker: there is nothing to ignore.
        if (defense > 0) defense *= 1 - hit.ignored();
        return hit.withAmount(defended(raised, defense));
    }

    /**
     * What the target's {@link AbsorbComponent} lets through of the hit; one used up is taken away.
     */
    private static Hit absorb(Entity target, Hit hit) {
        var shield = target.getComponent(AbsorbComponent.class);
        if (shield.isEmpty()) return hit;
        double through = shield.get().absorb(hit.amount());
        if (shield.get().amount <= 0) target.removeComponent(AbsorbComponent.class);
        return hit.withAmount(through);
    }

    /**
     * {@code amount} damage changed by {@code damageTaken} percent: 20 makes it a fifth more, -20 a fifth less.
     */
    public static double raised(double amount, double damageTaken) {
        return amount * (1 + damageTaken / 100);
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
                .formatted(hit.hitKind(), hit.amount(), hit.crit() ? " (crit)" : "",
                    hit.result() == Hit.Result.LANDED ? "" : " (" + hit.result() + ")",
                    health.current())));
    }
}
