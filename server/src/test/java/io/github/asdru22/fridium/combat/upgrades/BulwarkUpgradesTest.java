package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.AttackClock;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.CombatRecord;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.perks.Thorns;
import io.github.asdru22.fridium.components.combat.GuardComponent;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.JudgementAbility;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.BastionSystem;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.ai.AggroSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Guard, Taunt Totem and each upgrade of the paladin's Bulwark, alone, on systems in the order of a match.
 */
class BulwarkUpgradesTest {
    private static final float DELTA = 0.05f;
    private static final Bastion BASTION = new Bastion(new Sphere(3), 0.5, 60, HitArea.blow(new Sphere(3)));
    private static final Level LEVEL = Level.parse("P...", "....");

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World().addSystem(new EffectRuleSystem()).addSystem(new BastionSystem(hits))
        .addSystem(new AggroSystem()).addSystem(new HitReactionSystem(LEVEL)).addSystem(new FacingSystem())
        .addSystem(new EffectSystem()).addSystem(new TotemSystem(hits)).addSystem(new JudgementSystem())
        .addSystem(new DeathSystem());
    /**
     * At the origin, aiming along +f.
     */
    private final Entity paladin = hero(0, 0);

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 100).with(Stat.DAMAGE, 10)
                .with(Stat.ATTACK_SPEED, 1).with(Stat.MOVE_SPEED, 5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity hero(float f, float g) {
        var aim = new AimComponent();
        aim.dir.set(1, 0);
        return actor(Team.HEROES, f, g)
            .addComponent(PerksComponent.class, new PerksComponent(List.of()))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(AimComponent.class, aim)
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(FacingComponent.class, new FacingComponent(Direction.DOWN_LEFT));
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g).addComponent(AggroComponent.class, new AggroComponent(8));
    }

    private void learn(AbilityUpgrade upgrade) {
        paladin.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void raise() {
        Abilities.GUARD.cast(world, paladin, new Vector3());
        world.update(DELTA);
    }

    private void attack() {
        var clock = new AttackClock();
        clock.pressed = true;
        assertTrue(Combat.startAttack(paladin, clock, new Vector2(1, 0), CombatRecord.NONE));
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds - 1e-4f; t += DELTA) world.update(DELTA);
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    private static double lost(Entity e) {
        return health(e).max() - health(e).current();
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static AggroComponent aggro(Entity e) {
        return e.getComponent(AggroComponent.class).orElseThrow();
    }

    private static EffectsComponent.Active effect(Entity e, EffectDef def) {
        return e.getComponent(EffectsComponent.class).orElseThrow().active().stream().filter(a -> a.def == def)
            .findFirst().orElse(null);
    }

    /**
     * Whether {@code target} loses health to a hit of {@code amount} by {@code attacker}, from where it stands.
     */
    private boolean hurts(Entity attacker, Entity target, double amount) {
        target.removeComponent(InvulnerableComponent.class);
        double before = health(target).current();
        var from = attacker.getComponent(TransformComponent.class).orElseThrow().pos;
        var to = target.getComponent(TransformComponent.class).orElseThrow().pos;
        hits.land(attacker, target, new Hit(amount, false, Hit.Kind.MELEE), new Vector2(to.x - from.x, to.y - from.y), 0);
        return health(target).current() < before;
    }

    /**
     * Whether a hit on the paladin from {@code degrees} off its aim lands.
     */
    private boolean hurtsFrom(double degrees) {
        double rad = Math.toRadians(degrees);
        return hurts(foe((float) Math.cos(rad), (float) Math.sin(rad)), paladin, 1);
    }

    @Test
    void guardBlocksTheFrontAndNotTheBack() {
        assertTrue(hurtsFrom(0), "nothing is blocked without it");
        raise();
        for (double front : new double[]{0, 59, -59}) assertFalse(hurtsFrom(front), front + " degrees");
        for (double back : new double[]{61, -61, 180}) assertTrue(hurtsFrom(back), back + " degrees");
        run(5);
        assertTrue(hurtsFrom(0), "it is over");
    }

    @Test
    void aHitFromNowhereIsNotBlocked() {
        raise();
        hits.land(foe(1, 0), paladin, new Hit(5, false, Hit.Kind.MAGIC), new Vector2(), 0);
        assertEquals(5, lost(paladin), 1e-6);
    }

    @Test
    void ironWillWidensTheArcAndDoesNotSlowMore() {
        stats(paladin).with(Stat.BRACE_POWER, 20);
        raise();
        assertFalse(hurtsFrom(71));
        assertTrue(hurtsFrom(73));
        assertEquals(3, stats(paladin).value(Stat.MOVE_SPEED), 1e-6);
        assertEquals(144, Abilities.GUARD.args(stats(paladin)).get("arc"), 1e-6);
    }

    @Test
    void theHeroFacesItsAimWhileGuarding() {
        var velocity = paladin.getComponent(VelocityComponent.class).orElseThrow().v;
        var facing = paladin.getComponent(FacingComponent.class).orElseThrow();
        velocity.set(-1, 0, 0);
        raise();
        assertEquals(Direction.UP_RIGHT, facing.direction);
        velocity.set(0, 0, 0);
        paladin.getComponent(AimComponent.class).orElseThrow().dir.set(0, -1);
        run(DELTA);
        assertEquals(Direction.DOWN_RIGHT, facing.direction, "standing still too");
        velocity.set(-1, 0, 0);
        run(5);
        assertEquals(Direction.DOWN_LEFT, facing.direction, "where it walks again");
    }

    @Test
    void attackingEndsGuardAndTheAttackGoesThrough() {
        raise();
        assertTrue(paladin.hasComponent(GuardComponent.class));
        attack();
        assertNull(effect(paladin, Effects.GUARDING));
        assertTrue(hurts(paladin, foe(1, 0), 10));
        run(DELTA);
        assertFalse(paladin.hasComponent(GuardComponent.class), "its wall goes with it");
        assertTrue(hurtsFrom(0));
        assertEquals(5, stats(paladin).value(Stat.MOVE_SPEED), 1e-6);
    }

    @Test
    void attackingDoesNotEndBrace() {
        Abilities.BRACE.cast(world, paladin, new Vector3());
        attack();
        assertNotNull(effect(paladin, Effects.BRACED));
    }

    @Test
    void sharedVigilHoldsBehindGuardToo() {
        learn(new SharedVigil(new Sphere(3)));
        var friend = hero(0, 2);
        raise();
        assertEquals(-15, stats(friend).value(Stat.DAMAGE_TAKEN));
    }

    @Test
    void challengeTauntsFoesNearbyEvenWhenRaisedAgain() {
        learn(new Challenge(new Sphere(4), 4, 0.3f, 3));
        var near = foe(3, 0);
        var far = foe(5, 0);
        raise();
        assertSame(paladin, aggro(near).target);
        assertTrue(aggro(near).taunted);
        assertNull(aggro(far).target);
        far.getComponent(TransformComponent.class).orElseThrow().pos.x = 2;
        raise();
        assertTrue(aggro(far).taunted, "raised while still up");
    }

    @Test
    void eachBlockMakesGuardLastLongerUpToTheLimit() {
        learn(new Challenge(new Sphere(4), 4, 0.3f, 3));
        stats(paladin).with(Stat.BRACE_SECONDS, 2);
        raise();
        assertFalse(hurtsFrom(0));
        assertEquals(7.3f, effect(paladin, Effects.GUARDING).duration(), 1e-4);
        assertTrue(hurtsFrom(180));
        assertEquals(7.3f, effect(paladin, Effects.GUARDING).duration(), 1e-4, "only blocked hits count");
        for (int i = 0; i < 20; i++) hurtsFrom(0);
        assertEquals(10, effect(paladin, Effects.GUARDING).duration(), 1e-4);
    }

    @Test
    void spikedShieldHurtsOnlyWhoWasBlocked() {
        learn(new SpikedShield(new Thorns(4)));
        var front = foe(1, 0);
        var back = foe(-1, 0);
        raise();
        assertFalse(hurts(front, paladin, 10));
        assertTrue(hurts(back, paladin, 10));
        assertEquals(4, lost(front), 1e-6);
        assertEquals(0, lost(back), 1e-6);
    }

    @Test
    void spikesAgainstThornsEndAfterOneExchange() {
        learn(new SpikedShield(new Thorns(4)));
        paladin.getComponent(PerksComponent.class).orElseThrow().wear(List.of(new Thorns(4)));
        var foe = foe(1, 0).addComponent(PerksComponent.class, new PerksComponent(List.of(new Thorns(3))));
        raise();
        hurts(foe, paladin, 10);
        assertEquals(4, lost(foe), 1e-6);
        assertEquals(0, lost(paladin), 1e-6, "it is invulnerable for a moment after the block");

        foe.removeComponent(InvulnerableComponent.class);
        paladin.removeComponent(InvulnerableComponent.class);
        // A follow-up strike grants no such moment.
        hits.followUp(foe, paladin, new Hit(10, false, Hit.Kind.MELEE), new Vector2(-1, 0), 0);
        assertEquals(8, lost(foe), 1e-6);
        assertEquals(0, lost(paladin), 1e-6, "nothing answers a hit back");
    }

    @Test
    void bastionCoversAlliesBehindItAndNobodyElse() {
        learn(BASTION);
        var foe = foe(0, 1);
        var behind = hero(-2, 0);
        var pet = actor(Team.HEROES, -1, 1);
        var far = hero(-4, 0);
        var front = hero(2, 0);
        var totem = actor(Team.HEROES, -1, 0).addComponent(TotemComponent.class,
            new TotemComponent(Totems.SHIELD, paladin, "test"));
        raise();
        assertFalse(hurts(foe, behind, 10));
        assertFalse(hurts(foe, pet, 10));
        for (var e : List.of(far, front, totem)) assertTrue(hurts(foe, e, 10));

        behind.getComponent(TransformComponent.class).orElseThrow().pos.x = 1;
        run(DELTA);
        assertTrue(hurts(foe, behind, 10), "it stepped out");
        run(5);
        assertTrue(hurts(foe, pet, 10), "the guard is over");
    }

    @Test
    void bastionsCoverEndsWithItsHero() {
        learn(BASTION);
        var foe = foe(2, 0);
        var behind = hero(-2, 0);
        raise();
        assertFalse(hurts(foe, paladin, 80));
        health(paladin).set(0);
        run(DELTA);
        run(DELTA);
        assertTrue(hurts(foe, behind, 10));
        run(5);
        assertEquals(0, lost(foe), "no burst for the dead");
    }

    @Test
    void blockedDamageBurstsOutWhenGuardEnds() {
        learn(BASTION);
        var foe = foe(2, 0);
        var far = foe(4, 0);
        var behind = hero(-2, 0);
        raise();
        hurts(foe, paladin, 30);
        hurts(foe, behind, 10);
        hurts(foe(-1, 0), paladin, 50);
        assertEquals(0, lost(foe), 1e-6);
        run(5);
        assertEquals(20, lost(foe), 1e-6, "half of what was blocked, the ally's hit included");
        assertEquals(0, lost(far), 1e-6);
        assertEquals(0, lost(behind), 1e-6);
        raise();
        run(5);
        assertEquals(20, lost(foe), 1e-6, "nothing was blocked this time");
    }

    @Test
    void theBurstReachesAFoeTheEndingAttackJustHitAndHasALimit() {
        learn(BASTION);
        var foe = foe(1, 0);
        raise();
        hurts(foe, paladin, 1000);
        attack();
        hurts(paladin, foe, 10);
        run(DELTA);
        assertEquals(70, lost(foe), 1e-6);
    }

    @Test
    void theTauntTotemDrawsFoesInReachWithAsMuchHealthAsItsOwner() {
        var near = foe(4, 0);
        var far = foe(5.5f, 0);
        Abilities.TAUNT_TOTEM.cast(world, paladin, new Vector3());
        var totem = world.first(TotemComponent.class).orElseThrow();
        assertEquals(100, health(totem).max(), 1e-6);
        run(3);
        assertSame(totem, aggro(near).target);
        assertTrue(aggro(near).taunted);
        assertEquals(1, aggro(near).taunts, "renewing a taunt shows no new mark");
        assertNull(aggro(far).target);
        run(7.1f);
        assertNull(aggro(near).target, "it is gone");
    }

    @Test
    void totemPowerWidensTheTaunt() {
        stats(paladin).with(Stat.TOTEM_POWER, 20);
        var foe = foe(5.5f, 0);
        Abilities.TAUNT_TOTEM.cast(world, paladin, new Vector3());
        run(1);
        assertTrue(aggro(foe).taunted);
        assertEquals(6, Abilities.TAUNT_TOTEM.args(stats(paladin)).get("radius"), 1e-6);
    }

    @Test
    void spiteHurtsWhoHitsTheTotem() {
        learn(new Spite(new Thorns(5)));
        var foe = foe(1, 0);
        Abilities.TAUNT_TOTEM.cast(world, paladin, new Vector3());
        var totem = world.first(TotemComponent.class).orElseThrow();
        run(1);
        assertEquals(0, lost(foe), 1e-6, "wearing down is no hit");
        assertTrue(hurts(foe, totem, 10));
        assertEquals(5, lost(foe), 1e-6);
    }

    @Test
    void shakenFaithWeakensTheMarkedFoeWhileMarked() {
        learn(new ShakenFaith());
        var first = foe(1, 0);
        var second = foe(2, 0);
        JudgementAbility.mark(paladin, first);
        assertEquals(8.5, stats(first).value(Stat.DAMAGE), 1e-6);
        JudgementAbility.mark(paladin, second);
        assertEquals(10, stats(first).value(Stat.DAMAGE), 1e-6);
        assertEquals(8.5, stats(second).value(Stat.DAMAGE), 1e-6);
        run(JudgementAbility.SECONDS + DELTA);
        assertEquals(10, stats(second).value(Stat.DAMAGE), 1e-6);
    }
}
