package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.KeptArrows;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.perks.QuickReload;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.HurtingGroundComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StuckArrowsComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.AbilityUpgrade;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.ability.AreaFlashSystem;
import io.github.asdru22.fridium.systems.ability.ArrowRainSystem;
import io.github.asdru22.fridium.systems.ability.WireSystem;
import io.github.asdru22.fridium.systems.combat.EffectRuleSystem;
import io.github.asdru22.fridium.systems.combat.EffectSystem;
import io.github.asdru22.fridium.systems.combat.HitReactionSystem;
import io.github.asdru22.fridium.systems.combat.HurtingGroundSystem;
import io.github.asdru22.fridium.systems.combat.KeptArrowSystem;
import io.github.asdru22.fridium.systems.combat.ProjectileSystem;
import io.github.asdru22.fridium.systems.combat.ReturningArrowSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What the Skirmisher's skills do, each learned alone: the systems of a match that matter to them, in its order.
 */
class SkirmisherUpgradesTest {
    private static final int SIZE = 20;
    private static final float TICK = Network.TICK, FLOOR = Level.FLOOR_H;
    private static final int MOST = 8;
    private static final double BURST = 40;
    /**
     * Arrows of one hero that may lie on the ground.
     */
    private static final int LYING = 40;
    private static final Pincushion PINCUSHION = new Pincushion(MOST, BURST);

    private final HitResolver hits = new HitResolver(new SplittableRandom(1));
    private final Level level = walled();
    private final World world = systems(level);
    private final Entity archer = actor(Team.HEROES, 15, 15);

    private World systems(Level level) {
        return new World().addSystem(new EffectRuleSystem()).addSystem(new ReturningArrowSystem())
            .addSystem(new PhysicsSystem(level)).addSystem(new ProjectileSystem(new SplittableRandom(2), level, hits))
            .addSystem(new KeptArrowSystem(hits)).addSystem(new WireSystem(level, hits))
            .addSystem(new ArrowRainSystem(new SplittableRandom(3))).addSystem(new HurtingGroundSystem(hits))
            .addSystem(new HitReactionSystem(level)).addSystem(new EffectSystem()).addSystem(new AreaFlashSystem());
    }

    /**
     * Open floor with a pillar at (3, 3).
     */
    private static Level walled() {
        var b = Level.builder(SIZE, SIZE);
        for (int f = 0; f < SIZE; f++) for (int g = 0; g < SIZE; g++) b.column(f, g, List.of(Blocks.GRASS));
        return b.column(3, 3, List.of(Blocks.GRASS, Blocks.PILLAR, Blocks.PILLAR)).build();
    }

    private Entity actor(Team team, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, FLOOR))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.CRIT_CHANCE, -5))
            .addComponent(EffectsComponent.class, new EffectsComponent())
            .addComponent(AbilitiesComponent.class, new AbilitiesComponent())
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private Entity foe(float f, float g) {
        return actor(Team.MONSTERS, f, g);
    }

    private static void learn(Entity hero, AbilityUpgrade... upgrades) {
        for (var upgrade : upgrades) hero.getComponent(AbilitiesComponent.class).orElseThrow().upgrade(upgrade);
    }

    private void pass(float seconds) {
        for (int i = 0; i < Math.round(seconds / TICK); i++) world.update(TICK);
    }

    private static StatsComponent stats(Entity e) {
        return e.getComponent(StatsComponent.class).orElseThrow();
    }

    private static EffectsComponent effects(Entity e) {
        return e.getComponent(EffectsComponent.class).orElseThrow();
    }

    private static ProjectileComponent shot(Entity e) {
        return e.getComponent(ProjectileComponent.class).orElseThrow();
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        double lost = health.max() - health.current();
        health.set(health.max());
        return lost;
    }

    /**
     * An arrow of {@code by} that deals 1, with invulnerability frames of its own, flying along f from {@code (f, g)}.
     */
    private Entity arrow(Entity by, float f, float g) {
        var arrow = ProjectileSpawner.spawn(world, Projectiles.ARROW, by, new Vector3(f, g, FLOOR + Launch.HEIGHT),
            new Vector3(12, 0, 0), new Vector2(1, 0), 0, Combat.abilityHit(by, 1));
        shot(arrow).source = arrow;
        return arrow;
    }

    /**
     * Shoots {@code arrows} that stay into {@code foe}, all at once.
     */
    private void shoot(Entity by, Entity foe, int arrows) {
        var at = foe.getComponent(TransformComponent.class).orElseThrow().pos;
        for (int i = 0; i < arrows; i++) KeptArrows.keep(by, shot(arrow(by, at.x - 1, at.y)));
        pass(0.2f);
    }

    /**
     * An arrow of {@code by} that stays, stuck in the ground at {@code (f, g)} a few ticks from now.
     */
    private Entity drop(Entity by, float f, float g) {
        var arrow = ProjectileSpawner.spawn(world, Projectiles.ARROW, by, new Vector3(f, g, FLOOR + 0.1f),
            new Vector3(0, 0, -5), new Vector2(1, 0), 0, Combat.abilityHit(by, 1));
        KeptArrows.keep(by, shot(arrow));
        return arrow;
    }

    private static int stuck(Entity foe) {
        return Math.round(effects(foe).power(Effects.PINCUSHION));
    }

    private int projectiles() {
        int[] count = {0};
        world.each(ProjectileComponent.class, p -> count[0]++);
        return count[0];
    }

    private void rainShots(float seconds) {
        effects(archer).apply(stats(archer), Effects.RAIN_SHOTS, seconds);
        world.update(TICK);
    }

    @Test
    void theEighthArrowBurstsAndEmptiesTheCount() {
        learn(archer, PINCUSHION);
        var foe = foe(8, 6);
        shoot(archer, foe, MOST - 1);
        assertEquals(MOST - 1, stuck(foe));
        assertEquals(MOST - 1, lost(foe), 1e-3);

        shoot(archer, foe, 1);
        assertEquals(1 + BURST, lost(foe), 1e-3);
        assertEquals(0, stuck(foe));
        assertFalse(foe.hasComponent(StuckArrowsComponent.class));
        shoot(archer, foe, 1);
        assertEquals(1, stuck(foe), "counts from the start again");
    }

    @Test
    void arrowsOfTwoArchersCountApart() {
        var other = actor(Team.HEROES, 15, 5);
        learn(archer, PINCUSHION);
        learn(other, PINCUSHION);
        var foe = foe(8, 6);
        shoot(archer, foe, 5);
        shoot(other, foe, 4);
        assertEquals(9, lost(foe), 1e-3, "nine in it, but nobody's eight");
        assertEquals(5, stuck(foe), "shows whoever has the most");
        shoot(other, foe, 4);
        assertEquals(4 + BURST, lost(foe), 1e-3);
        assertEquals(5, stuck(foe), "the others stay");
    }

    @Test
    void arrowsFallOutOfAFoeInTime() {
        learn(archer, PINCUSHION);
        var foe = foe(8, 6);
        shoot(archer, foe, 3);
        pass(KeptArrows.SECONDS - 0.5f);
        assertEquals(3, stuck(foe));
        pass(0.5f);
        assertEquals(0, stuck(foe));
    }

    @Test
    void arrowsStayInNobodyWithoutPincushion() {
        var foe = foe(8, 6);
        shoot(archer, foe, MOST);
        assertEquals(MOST, lost(foe), 1e-3);
        assertEquals(0, stuck(foe));
    }

    @Test
    void shrapnelReachesTheFoesAroundEvenOfADeadOne() {
        learn(archer, PINCUSHION, new Shrapnel(20, 1.5f));
        var foe = foe(8, 6);
        var near = foe(8, 7);
        var far = foe(8, 9);
        foe.getComponent(HealthComponent.class).orElseThrow().set(MOST - 0.5);
        shoot(archer, foe, MOST);
        assertFalse(Combat.alive(foe));
        assertEquals(20, lost(near), 1e-3);
        assertEquals(0, lost(far));
        assertEquals(0, lost(archer));
    }

    @Test
    void endlessRainMakesTheRainLongerUpToItsLimit() {
        learn(archer, PINCUSHION, new EndlessRain(0.5f, 3));
        float seconds = Abilities.RAIN_SHOTS.seconds(stats(archer));
        rainShots(seconds);
        var foe = foe(8, 6);
        float before = effects(archer).left(Effects.RAIN_SHOTS);
        shoot(archer, foe, MOST);
        assertEquals(before - 0.2f + 0.5f, effects(archer).left(Effects.RAIN_SHOTS), 1e-2);
        for (int i = 0; i < 9; i++) shoot(archer, foe, MOST);
        assertEquals(before - 2 + 3, effects(archer).left(Effects.RAIN_SHOTS), 1e-2);
    }

    @Test
    void eachShotDropsArrowsWhereItStopsWhileRainShotsRuns() {
        var before = arrow(archer, 5, 10);
        hits.shot(archer, shot(before));
        assertFalse(shot(before).kept);
        pass(2);
        assertEquals(0, projectiles(), "gone as fast as ever");

        rainShots(3);
        hits.shot(archer, shot(arrow(archer, 5, 10)));
        pass(2);
        assertEquals(1 + 2, projectiles(), "15% of 15 arrows");
        world.each(ProjectileComponent.class, p -> assertTrue(p.kept && !p.flying()));
        pass(KeptArrows.SECONDS);
        assertEquals(0, projectiles());
    }

    @Test
    void fullQuiverAndSharpRainCountForRainShots() {
        var args = Abilities.RAIN_SHOTS.args(stats(archer));
        assertEquals(2, args.get("arrows"));
        stats(archer).with(Stat.ARROW_RAIN_ARROWS, 5).with(Stat.ARROW_RAIN_POWER, 20);
        var better = Abilities.RAIN_SHOTS.args(stats(archer));
        assertEquals(3, better.get("arrows"));
        assertEquals(args.get("damage") * 1.2, better.get("damage"), 1e-3);
    }

    @Test
    void anArcherHasFortyArrowsOnTheGroundAndTheOldestGoFirst() {
        var other = actor(Team.HEROES, 1, 18);
        var others = drop(other, 2, 15);
        var oldest = drop(archer, 1, 8);
        pass(0.2f);
        for (int i = 0; i < LYING - 1; i++) drop(archer, 1 + i % 13, 6);
        pass(0.2f);
        assertTrue(world.contains(oldest), "forty are allowed");
        var newest = drop(archer, 1, 9);
        pass(0.2f);
        assertFalse(world.contains(oldest));
        assertTrue(world.contains(newest));
        assertTrue(world.contains(others), "another hero's do not count");
        assertEquals(LYING + 1, projectiles());
    }

    @Test
    void retrievalGivesManaOncePerArrowAndLeavesIt() {
        learn(archer, new Retrieval(1));
        var mana = new ManaComponent(100);
        archer.addComponent(ManaComponent.class, mana);
        var arrow = drop(archer, 15, 15);
        var others = drop(actor(Team.HEROES, 1, 18), 15, 15);
        pass(0.5f);
        assertFalse(shot(arrow).drained, "with full mana it keeps what it has");
        assertTrue(mana.spend(50));
        pass(0.5f);
        assertEquals(51, mana.current(), 1e-6);
        assertTrue(world.contains(arrow));
        assertFalse(shot(others).drained);
    }

    @Test
    void recallHitsEachFoeOncePerArrow() {
        learn(archer, PINCUSHION, new Recall(8, 18));
        rainShots(1);
        drop(archer, 5, 15);
        drop(archer, 6, 15);
        var inWay = foe(10, 15);
        var aside = foe(10, 12);
        pass(0.5f);
        assertEquals(0, lost(inWay));
        pass(2);
        assertEquals(2 * 8, lost(inWay), 1e-3);
        assertEquals(0, lost(aside));
        assertEquals(0, projectiles(), "none is left, neither there nor on the hero");
    }

    @Test
    void recallPullsArrowsOutOfFoesAndThroughWalls() {
        archer.getComponent(TransformComponent.class).orElseThrow().pos.set(3, 9, FLOOR);
        learn(archer, PINCUSHION, new Recall(8, 18));
        rainShots(1);
        var full = foe(3, 1);
        var behind = foe(3, 6);
        shoot(archer, full, 3);
        assertEquals(3, lost(full), 1e-3);
        pass(2);
        assertEquals(3 * 8, lost(full), 1e-3, "hurt as they leave it");
        assertEquals(3 * 8, lost(behind), 1e-3, "past the pillar between");
        assertEquals(0, stuck(full));
    }

    @Test
    void nothingIsRecalledToADeadArcher() {
        learn(archer, new Recall(8, 18));
        rainShots(1);
        var arrow = drop(archer, 5, 15);
        pass(0.2f);
        archer.getComponent(HealthComponent.class).orElseThrow().set(0);
        pass(2);
        assertTrue(world.contains(arrow));
    }

    /**
     * A wire of the archer from (8, 2) to (8, 6), or a field on both sides of it.
     */
    private void string(Vector3... ends) {
        stats(archer).with(Stat.TRIPWIRE_LENGTH, 10);
        var shots = new TripwireComponent(ends.length);
        System.arraycopy(ends, 0, shots.ends, 0, ends.length);
        shots.shot = ends.length;
        archer.addComponent(TripwireComponent.class, shots);
        world.update(TICK);
        assertTrue(world.first(WireComponent.class).isPresent());
    }

    @Test
    void acceleratorBoostsAProjectileOnceHoweverLongItIsInAField() {
        learn(archer, new Accelerator(0.4, 0.2));
        string(new Vector3(6, 2, FLOOR), new Vector3(6, 8, FLOOR), new Vector3(11, 5, FLOOR));
        var arrow = arrow(archer, 5, 5);
        pass(0.05f);
        assertEquals(1, shot(arrow).power, "not there yet");
        pass(0.15f);
        assertEquals(1.2, shot(arrow).power, 1e-6);
        assertEquals(1.4f, Pace.of(arrow), 1e-6);
        assertTrue(arrow.getComponent(TransformComponent.class).orElseThrow().pos.x > 5 + 0.2f * 12 + 0.2f, "it is ahead");
    }

    @Test
    void acceleratorHelpsAlliesNotFoesEvenRightBeforeTheyHit() {
        learn(archer, new Accelerator(0.4, 0.2));
        string(new Vector3(8, 2, FLOOR), new Vector3(8, 8, FLOOR));
        // Behind the wire, but too far from it to be hurt by it.
        var foe = foe(8.5f, 5);
        arrow(actor(Team.HEROES, 1, 18), 7, 5);
        var hostile = arrow(foe(5, 18), 7, 3);
        pass(0.12f);
        assertEquals(1.2, lost(foe), 1e-3);
        assertEquals(1, shot(hostile).power);
        assertEquals(1, Pace.of(hostile));
    }

    @Test
    void quickReloadStopsAtHalfPriceAndStartsOverAfterACast() {
        var reload = new QuickReload(0.1, 5);
        learn(archer, reload);
        archer.addComponent(PerksComponent.class, new PerksComponent(List.of(reload)));
        var foe = foe(8, 6);
        double full = Abilities.LIGHT_BEAM.price(archer);
        for (int hit = 1; hit <= 7; hit++) {
            hits.land(archer, foe, new Hit(1, false, Hit.Kind.RANGED).byWeapon(), new Vector2(1, 0), 0);
            assertEquals(full * (1 - 0.1 * Math.min(hit, 5)), Abilities.LIGHT_BEAM.price(archer), 1e-4, hit + " hits");
            pass(0.3f);
        }
        Abilities.LIGHT_BEAM.cast(world, archer, new Vector2(1, 15));
        assertEquals(full, Abilities.LIGHT_BEAM.price(archer), 1e-6);
        hits.land(archer, foe, Combat.abilityHit(archer, 1), new Vector2(1, 0), 0);
        assertEquals(full, Abilities.LIGHT_BEAM.price(archer), 1e-6, "only hits of the weapon count");
    }

    /**
     * The archer's hook pulls it away from (10, 10).
     */
    private void part() {
        new PartingShots(4, 6, 7).tookOff(world, level, archer, new Vector3(10, 10, FLOOR));
    }

    @Test
    void partingShotsSpreadOverTheNearestFoes() {
        var foes = List.of(foe(10, 11), foe(8, 10), foe(10, 7), foe(14, 10), foe(10, 15));
        part();
        assertEquals(4, projectiles());
        pass(1);
        for (var foe : foes.subList(0, 4)) assertEquals(6, lost(foe), 1e-3);
        assertEquals(0, lost(foes.get(4)), "the fifth nearest");
    }

    @Test
    void partingShotsStartOverWithTheNearestFoe() {
        var far = foe(13, 13);
        var near = foe(12, 10);
        var middle = foe(10, 7);
        part();
        pass(1);
        assertEquals(12, lost(near), 1e-3);
        assertEquals(6, lost(middle), 1e-3);
        assertEquals(6, lost(far), 1e-3);
    }

    @Test
    void partingShotsHitOneFoeWithAllArrowsUpToTheirReach() {
        for (float distance : new float[]{0.2f, 1, 3.5f, 6.9f}) {
            var foe = foe(10 + distance, 10);
            part();
            pass(1);
            assertEquals(4 * 6, lost(foe), 1e-3, "from " + distance);
            world.despawn(foe);
            world.update(TICK);
        }
    }

    @Test
    void partingShotsNeedAFoeInReachThatNoBlockHides() {
        actor(Team.HEROES, 11, 10);
        foe(10, 17.2f);
        part();
        assertEquals(0, projectiles());
        // Behind the pillar at (3, 3).
        foe(3, 1);
        new PartingShots(4, 6, 7).tookOff(world, level, archer, new Vector3(3, 5, FLOOR));
        assertEquals(0, projectiles());
    }

    @Test
    void smallRainsRenewTheThornsUnderThemInsteadOfAddingMore() {
        var thorns = new ThornyGround(4, 0.5f, 4);
        var at = new Vector3(8, 6, FLOOR);
        var foe = foe(8, 6);
        thorns.landed(world, archer, at, 1);
        pass(3);
        lost(foe);
        thorns.landed(world, archer, at, 1);
        int[] grounds = {0};
        world.each(HurtingGroundComponent.class, g -> grounds[0]++);
        assertEquals(1, grounds[0]);
        pass(2);
        assertEquals(4 * 4, lost(foe), 4 + 1e-3, "still there, and no more than one's worth");
        pass(3);
        assertTrue(world.first(HurtingGroundComponent.class).isEmpty());
    }
}
