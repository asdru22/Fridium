package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.Ability;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.abilities.JudgementAbility;
import io.github.asdru22.fridium.content.abilities.LeapAbility;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.DashSystem;
import io.github.asdru22.fridium.systems.ability.JudgementSystem;
import io.github.asdru22.fridium.systems.ability.LeapChainSystem;
import io.github.asdru22.fridium.systems.ability.TotemSystem;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Intercept and each upgrade of the paladin's Vanguard, alone, on systems in the order of a match.
 */
class VanguardUpgradesTest {
    private static final Level LEVEL = Level.parse(
        "P..............",
        "...............",
        "...............",
        "...............");
    private static final FallenStar STAR = new FallenStar(new LeapAbility.Impact(25, HitArea.blow(new Sphere(3))), 2);

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final World world = new World().addSystem(new EffectRuleSystem()).addSystem(new DashSystem(LEVEL, hits))
        .addSystem(new LeapChainSystem()).addSystem(new PhysicsSystem(LEVEL)).addSystem(new HitReactionSystem(LEVEL))
        .addSystem(new EffectSystem()).addSystem(new TotemSystem(hits)).addSystem(new JudgementSystem())
        .addSystem(new DeathSystem());
    private final Entity paladin = hero(1, 1);

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MAX_HEALTH, 100).with(Stat.DAMAGE, 10))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity hero(float f, float g) {
        return actor(Team.HEROES, f, g)
            .addComponent(PerksComponent.class, new PerksComponent(List.of()))
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(ManaComponent.class, new ManaComponent(1000))
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GravityComponent.ACTOR))
            .addComponent(VelocityComponent.class, new VelocityComponent());
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private void learn(AbilityUpgrade... upgrades) {
        for (var u : upgrades) paladin.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(u);
    }

    /**
     * Casts as {@code PlayerInputSystem} does, and returns the mana it took.
     */
    private double cast(Ability ability, float f, float g) {
        var target = new Vector3(f, g, Level.FLOOR_H);
        assertEquals(Optional.empty(), ability.refuse(world, paladin, target));
        double price = ability.price(paladin);
        assertTrue(mana().spend(price));
        ability.cast(world, paladin, target);
        return price;
    }

    /**
     * Leaps at the cursor and lands; returns the mana it took.
     */
    private double leap(float f, float g) {
        double price = cast(Abilities.INTERCEPT, f, g);
        land();
        return price;
    }

    private void land() {
        for (int i = 0; paladin.hasComponent(DashComponent.class); i++) {
            assertTrue(i < 60, "never lands");
            world.update(Network.TICK);
        }
    }

    private void run(float seconds) {
        for (float t = 0; t < seconds; t += Network.TICK) world.update(Network.TICK);
    }

    private ManaComponent mana() {
        return paladin.getComponent(ManaComponent.class).orElseThrow();
    }

    private static Vector3 at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.max() - health.current();
    }

    private static double damage(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow().value(Stat.DAMAGE);
    }

    private void hurt(Entity attacker, Entity target) {
        target.removeComponent(InvulnerableComponent.class);
        hits.land(attacker, target, new Hit(1, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
    }

    @Test
    void landsOnTheCursorWithNobodyAround() {
        assertEquals(30, leap(4, 1));
        assertEquals(4, at(paladin).x, 0.25f);
        assertEquals(Level.FLOOR_H, at(paladin).z, 1e-3f);
    }

    @Test
    void goesNoFartherThanItsRange() {
        leap(14, 1);
        assertEquals(1 + LeapAbility.RANGE, at(paladin).x, 0.25f);
    }

    @Test
    void leapsToWhoeverIsNearestTheCursorAndStopsShort() {
        var foe = foe(4, 1);
        hero(3, 2);
        leap(4.5f, 1);
        assertEquals(4 - LeapAbility.SHORT, at(paladin).x, 0.25f);
        assertEquals(15, lost(foe), 1e-6);

        var ally = hero(1, 1);
        leap(1, 1.5f);
        assertEquals(at(ally).x + LeapAbility.SHORT, at(paladin).x, 0.25f);
        assertEquals(0, lost(ally));
    }

    @Test
    void leavesOutWhoIsOutOfReach() {
        foe(7.5f, 1);
        leap(6, 3);
        assertEquals(3, at(paladin).y, 0.5f, "to the cursor, not to the foe near it");
    }

    @Test
    void foesFlownOverAreNotHit() {
        var under = foe(3, 1);
        var there = foe(5, 1);
        leap(5, 1);
        assertEquals(0, lost(under));
        assertEquals(15, lost(there), 1e-6);
    }

    @Test
    void aLeapOnTheSpotStillLands() {
        var foe = foe(1.4f, 1);
        leap(1.4f, 1);
        assertEquals(1, at(paladin).x, 1e-3f);
        assertEquals(15, lost(foe), 1e-6);
        assertEquals(30, leap(1, 1), "and works alone, on its own feet");
    }

    @Test
    void theLandingReachesAFoeAnAllyJustHit() {
        var foe = foe(4, 1);
        cast(Abilities.INTERCEPT, 4, 1);
        while (paladin.getComponent(DashComponent.class).map(d -> d.remaining > 0).orElse(false))
            world.update(Network.TICK);
        hurt(hero(5, 1), foe);
        world.update(Network.TICK);
        assertEquals(16, lost(foe), 1e-6);
    }

    @Test
    void noLeapStartsBeforeTheLastLanded() {
        cast(Abilities.INTERCEPT, 4, 1);
        world.update(Network.TICK);
        assertEquals(Optional.of(Outcome.ON_COOLDOWN), Abilities.INTERCEPT.refuse(world, paladin, new Vector3()));
        land();
        assertEquals(Optional.empty(), Abilities.INTERCEPT.refuse(world, paladin, new Vector3()));
    }

    @Test
    void aDeadLeaperHitsNobody() {
        learn(STAR);
        var foe = foe(4, 1);
        cast(Abilities.INTERCEPT, 4, 1);
        run(0.1f);
        paladin.getComponent(HealthComponent.class).orElseThrow().set(0);
        run(1);
        assertEquals(0, lost(foe));
    }

    @Test
    void chainInterceptGivesOneFreeLeapForAWhile() {
        learn(new ChainIntercept(2));
        assertEquals(30, leap(4, 1));
        run(1.8f);
        assertEquals(0, leap(1, 1));
        assertEquals(30, leap(4, 1), "a free one gives none");
        run(2.1f);
        assertEquals(30, leap(1, 1), "too late");
    }

    @Test
    void aFreeLeapNeedsNoMana() {
        learn(new ChainIntercept(2));
        leap(4, 1);
        mana().set(0);
        assertEquals(0, leap(1, 1));
    }

    @Test
    void aPaidLeapLeadsToThreeAtMostHoweverManyDie() {
        learn(new ChainIntercept(2), STAR);
        double[] paid = new double[4];
        for (int i = 0; i < paid.length; i++) {
            for (int k = 0; k < 3; k++) foe(4, 1 + k * 0.2f).getComponent(HealthComponent.class).orElseThrow().set(1);
            at(paladin).set(1, 1, Level.FLOOR_H);
            paid[i] = leap(4, 1);
            assertFalse(world.find(TeamComponent.class, HealthComponent.class,
                (e, team, health) -> team.team() == Team.MONSTERS && !health.isDead()).isPresent(), "all die");
        }
        assertArrayEquals(new double[]{30, 0, 0, 30}, paid);
    }

    @Test
    void theLastFreeLeapHasItsFullTimeAfterTheOneBefore() {
        learn(new ChainIntercept(2), STAR);
        foe(4, 1).getComponent(HealthComponent.class).orElseThrow().set(1);
        leap(4, 1);
        run(1.8f);
        assertEquals(0, leap(1, 1));
        run(1.8f);
        assertEquals(0, leap(4, 1));
    }

    @Test
    void fallenStarLandsWideAndHarder() {
        learn(STAR);
        var near = foe(5, 1);
        var far = foe(7, 1);
        leap(5, 1);
        assertEquals(25, lost(near), 1e-6);
        assertEquals(25, lost(far), 1e-6);
        assertEquals(30, leap(1, 1), "nobody died");
    }

    @Test
    void bodyguardStrengthensTheHeroAndTheAllyItLeaptTo() {
        learn(new Bodyguard(3));
        var ally = hero(4, 1);
        var other = hero(4, 3);
        leap(4, 1);
        assertEquals(12.5, damage(paladin), 1e-6);
        assertEquals(12.5, damage(ally), 1e-6);
        assertEquals(10, damage(other), 1e-6);
        run(3.1f);
        assertEquals(10, damage(paladin), 1e-6);

        var foe = foe(1, 1);
        leap(1, 1);
        assertEquals(12.5, damage(paladin), 1e-6, "alone too");
        assertEquals(10, damage(foe), 1e-6);
    }

    @Test
    void domeRushGivesHalfTheManaBackOncePerDash() {
        learn(new DomeRush(0.5));
        Abilities.SHIELD_TOTEM.cast(world, paladin, new Vector3());
        at(paladin).set(12, 1, Level.FLOOR_H);
        cast(Abilities.DASH, 14, 1);
        land();
        assertEquals(970, mana().current(), 1e-6, "far from it");
        at(paladin).set(2, 1, Level.FLOOR_H);
        cast(Abilities.DASH, 5, 1);
        land();
        assertEquals(955, mana().current(), 1e-6);
    }

    @Test
    void domeRushIgnoresOthersTotemsAndFreeLeaps() {
        learn(new DomeRush(0.5), new ChainIntercept(2));
        Abilities.SHIELD_TOTEM.cast(world, hero(1, 1), new Vector3());
        leap(3, 1);
        assertEquals(970, mana().current(), 1e-6);
        Abilities.SHIELD_TOTEM.cast(world, paladin, new Vector3());
        leap(1, 3);
        assertEquals(970, mana().current(), 1e-6);
    }

    @Test
    void riposteAddsHitsTakenWhileBracedToTheNextDashOnly() {
        learn(new Riposte(5, 5));
        var attacker = foe(1, 3);
        hurt(attacker, paladin);
        Abilities.BRACE.cast(world, paladin, new Vector3());
        world.update(Network.TICK);
        hurt(attacker, paladin);
        hurt(attacker, paladin);
        var foe = foe(4, 1);
        leap(4, 1);
        assertEquals(25, lost(foe), 1e-6, "two hits: the first was before Brace");
        leap(4, 1);
        assertEquals(40, lost(foe), 1e-6, "spent");
    }

    @Test
    void riposteCountsBlockedHitsUpToItsLimit() {
        learn(new Riposte(5, 5));
        paladin.getComponent(AimComponent.class).orElseThrow().dir.set(-1, 0);
        Abilities.GUARD.cast(world, paladin, new Vector3());
        world.update(Network.TICK);
        var attacker = foe(0, 3);
        for (int i = 0; i < 8; i++) hurt(attacker, paladin);
        assertEquals(0, lost(paladin), "blocked");
        var foe = foe(4, 1);
        cast(Abilities.DASH, 5, 1);
        land();
        assertEquals(35, lost(foe), 1e-6);
    }

    @Test
    void avengerPunishesFoesThatHurtAnAllyLately() {
        learn(new Avenger(0.5, 3));
        var guilty = foe(4, 1);
        var innocent = foe(4, 1.5f);
        hurt(guilty, actor(Team.HEROES, 5, 3));
        leap(4, 1.2f);
        assertEquals(22.5, lost(guilty), 1e-6);
        assertEquals(15, lost(innocent), 1e-6);
        run(3.1f);
        leap(4, 1.2f);
        assertEquals(37.5, lost(guilty), 1e-6, "it is long ago");
    }

    @Test
    void executeDoublesTheDashOnTheMarkedFoe() {
        learn(new Execute(2));
        var marked = foe(4, 1);
        var other = foe(4, 1.5f);
        JudgementAbility.mark(paladin, marked);
        leap(4, 1.2f);
        assertEquals(15 * 2 * 1.2, lost(marked), 1e-6, "and the mark's own 20%");
        assertEquals(15, lost(other), 1e-6);
    }

    @Test
    void descriptionsFollowTheStats() {
        var stats = new StatsComponent().with(Stat.DASH_POWER, 20).with(Stat.DASH_MANA_CUT, 8);
        assertEquals(18, Abilities.INTERCEPT.args(stats).get("damage"), 1e-6);
        assertEquals(22, Abilities.INTERCEPT.manaCost(stats), 1e-6);
        assertEquals(30, STAR.args(stats).get("damage"), 1e-6);
    }
}
