package io.github.asdru22.fridium.systems.combat;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.combat.Rush;
import io.github.asdru22.fridium.combat.RushEnd;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.perks.FrontBlock;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.FollowOwnerComponent;
import io.github.asdru22.fridium.components.ai.HiddenComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.SlowedComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.enemies.BullRush;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.physics.JumpHeight;
import io.github.asdru22.fridium.systems.ai.AggroSystem;
import io.github.asdru22.fridium.systems.ai.ChaseSystem;
import io.github.asdru22.fridium.systems.ai.RoamSystem;
import io.github.asdru22.fridium.systems.animation.AnimationSystem;
import io.github.asdru22.fridium.systems.physics.FacingSystem;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The brute's rush at its real speed, with everything that moves a mob around it in the order of a match.
 */
class RushSystemTest {
    private static final float TICK = Network.TICK;
    private static final Rush RUSH = ((BullRush) Enemies.ORC_BRUTE.ability()).rush();
    private static final int WINDUP = Math.round((RUSH.warning() + Network.DRAWN_LATE) / TICK);
    private static final String OPEN = ".".repeat(20);
    /**
     * What a strike and a rush of a brute as defined deal to someone without defense.
     */
    private static final double STRIKE = 22, DAMAGE = 2 * STRIKE;

    private Level level;
    private World world;
    private HitResolver hits;

    /**
     * A match's systems on open ground 20 tiles wide.
     */
    private void open() {
        var rows = new String[11];
        Arrays.fill(rows, OPEN);
        on(rows);
    }

    private void on(String... rows) {
        rows[0] = rows[0].indexOf('P') >= 0 ? rows[0] : "P" + rows[0].substring(1);
        on(Level.parse(rows));
    }

    private void on(Level on) {
        level = on;
        var rng = new SplittableRandom(1);
        hits = new HitResolver(rng);
        var nav = new NavGrids(level);
        world = new World()
            .addSystem(new AggroSystem())
            .addSystem(new RoamSystem(nav, rng))
            .addSystem(new ChaseSystem(nav))
            .addSystem(new StrikeSystem(rng, hits))
            .addSystem(new HopSystem(level))
            .addSystem(new RushSystem(rng, level, hits))
            .addSystem(new PhysicsSystem(level))
            .addSystem(new HitReactionSystem(level))
            .addSystem(new FacingSystem())
            .addSystem(new AnimationSystem())
            .addSystem(new DeathSystem());
    }

    private Entity brute(float f, float g) {
        return EnemySpawner.spawn(world, Enemies.ORC_BRUTE, f, g, MobGrowth.NONE.tougher(100), true);
    }

    /**
     * A mob with the body of a brute and another rush.
     */
    private Entity rusher(float f, float g, Rush rush) {
        var mob = EnemySpawner.spawn(world, Enemies.ORC_BRUTE, f, g);
        mob.getComponent(PerksComponent.class).orElseThrow().remove(BullRush.class);
        new BullRush(rush).give(mob);
        return mob;
    }

    private Entity foe(float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, level.topAt(f, g)))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(StatsComponent.class, new StatsComponent())
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private Entity hero(float f, float g) {
        return foe(f, g).addComponent(PlayerComponent.class, new PlayerComponent());
    }

    private static RushComponent rush(Entity mob) {
        return mob.getComponent(RushComponent.class).orElseThrow();
    }

    private static Vector3 pos(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private static double lost(Entity e) {
        var health = e.getComponent(HealthComponent.class).orElseThrow();
        return health.max() - health.current();
    }

    private void ticks(int n) {
        for (int i = 0; i < n; i++) world.update(TICK);
    }

    /**
     * Runs until the rush winding up or running is over.
     */
    private void finish(Entity mob) {
        for (int i = 0; rush(mob).announced(); i++) {
            assertTrue(i < 600, "never ends");
            ticks(1);
        }
    }

    private void hit(Entity attacker, Entity target, float awayF, float awayG) {
        assertTrue(hits.canHit(attacker, target));
        hits.land(attacker, target, new Hit(1, false, Hit.Kind.MELEE), new Vector2(awayF, awayG), 2);
    }

    /**
     * What a mob {@code size} times as large as a hero deals in passing to one {@code up} blocks above the ground.
     */
    private double inPassing(float size, float up) {
        open();
        var mob = brute(3, 5).addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR.scaled(size)));
        var jumper = hero(9, 5);
        rush(mob).cooldown = 0;
        ticks(1);
        assertTrue(rush(mob).announced());
        jumper.removeComponent(VelocityComponent.class);
        pos(jumper).z += up;
        finish(mob);
        return lost(jumper);
    }

    /**
     * As it passes under, the hero is at the top of the jump.
     */
    @Test
    void aJumpClearsTheRushOfABruteAndTwoThatOfTheWarlord() {
        assertEquals(DAMAGE, inPassing(1, 0), 1e-6);
        assertEquals(DAMAGE, inPassing(1, 0.9f), 1e-6, "lower than its head");
        assertEquals(0, inPassing(1, JumpHeight.single()));
        assertEquals(0, inPassing(1, JumpHeight.twice()));
        float warlord = Enemies.ORC_WARLORD.scale();
        assertEquals(DAMAGE, inPassing(warlord, JumpHeight.single()), 1e-6);
        assertEquals(0, inPassing(warlord, JumpHeight.twice()));
    }

    /**
     * Two blocks up, over its head.
     */
    @Test
    void someoneOnABridgeItRunsUnderIsNotHit() {
        var b = Level.builder(20, 11);
        for (int f = 0; f < 20; f++) for (int g = 0; g < 11; g++)
            b.column(f, g, f == 7 ? Blocks.stack(Blocks.GRASS, Blocks.AIR, Blocks.GRASS) : Blocks.stack(Blocks.GRASS));
        on(b.build());
        var brute = brute(3, 5);
        var bait = hero(9, 5);
        var above = hero(7, 5);
        pos(above).z = 3;
        rush(brute).cooldown = 0;
        ticks(1);
        assertTrue(rush(brute).announced());
        finish(brute);
        assertTrue(pos(brute).x > 8, "ran under it, to " + pos(brute).x);
        assertEquals(DAMAGE, lost(bait), 1e-6);
        assertEquals(0, lost(above));
    }

    /**
     * Its line was worked out from the steps of a run at full speed, so a slowed one only warns longer.
     */
    @Test
    void slowedItWarnsTwiceAsLongAndRunsAsFastAsEver() {
        int[] plain = warnsAndRuns(false), slowed = warnsAndRuns(true);
        assertEquals(2 * plain[0], slowed[0], 2, plain[0] + " ticks without");
        assertTrue(plain[1] > 10);
        assertEquals(plain[1], slowed[1]);
    }

    /**
     * Ticks a rush winds up, and those it runs.
     */
    private int[] warnsAndRuns(boolean slowed) {
        open();
        var brute = brute(3, 5);
        hero(9, 5);
        if (slowed) brute.addComponent(SlowedComponent.class, new SlowedComponent(0.5f));
        rush(brute).cooldown = 0;
        ticks(1);
        assertTrue(rush(brute).announced());
        var ticks = new int[2];
        for (int i = 0; rush(brute).announced(); i++) {
            assertTrue(i < 600, "never ends");
            ticks[rush(brute).phase == RushComponent.Phase.WINDUP ? 0 : 1]++;
            ticks(1);
        }
        return ticks;
    }

    @Test
    void itWarnsThenRunsItsLengthAndHitsForTwiceItsDamage() {
        open();
        var brute = brute(3, 5);
        var hero = hero(7, 5);
        ticks(1);
        var rush = rush(brute);
        assertTrue(rush.announced());
        assertEquals(9, rush.end.x, 1e-3f);
        assertEquals(5, rush.end.y, 1e-3f);

        ticks(WINDUP - 1);
        assertEquals(new Vector3(3, 5, 1), pos(brute), "stands still for the whole wind-up");
        assertEquals(0, lost(hero));

        ticks(Math.round(6 / RUSH.speed() / TICK) + 1);
        assertEquals(9, pos(brute).x, 1e-3f);
        assertEquals(5, pos(brute).y, 1e-3f);
        assertEquals(DAMAGE, lost(hero), 1e-6);
        ticks(1);
        assertFalse(rush.announced());
    }

    @Test
    void itsDamageGrowsWithTheMob() {
        open();
        EnemySpawner.spawn(world, Enemies.ORC_BRUTE, 3, 5, new MobGrowth(1, 1, 1.5, 1), true);
        var hero = hero(7, 5);
        ticks(WINDUP + 40);
        assertEquals(DAMAGE * 1.5, lost(hero), 1e-6);
    }

    @Test
    void itHitsEveryoneInTheWayOnceAndPushesThemOutOfIt() {
        open();
        var brute = brute(3, 5);
        var left = hero(6, 5.3f);
        var right = hero(7, 4.7f);
        var pet = foe(8, 5);
        var beside = hero(7, 5.7f);
        var behind = hero(2.6f, 5);
        behind.addComponent(HiddenComponent.class, new HiddenComponent());
        ticks(1);
        // Straight along the row, whoever it picked.
        rush(brute).dir.set(1, 0);
        ticks(WINDUP - 1);
        for (int i = 0; i < 40; i++) {
            ticks(1);
            // Not even once its invulnerability is over.
            for (var e : List.of(left, right, pet)) e.removeComponent(InvulnerableComponent.class);
        }
        for (var e : List.of(left, right, pet)) assertEquals(DAMAGE, lost(e), 1e-6);
        assertEquals(0, lost(beside), "a step aside is enough");
        assertEquals(0, lost(behind), "not in its way");
        assertTrue(pos(left).y > 5 + RUSH.halfWidth(), "thrown to its left: " + pos(left));
        assertTrue(pos(right).y < 5 - RUSH.halfWidth(), "thrown to its right: " + pos(right));
    }

    @Test
    void theLineStaysWhereItIsWhateverTheTargetDoes() {
        List<java.util.function.Consumer<Entity>> doings = List.of(
            hero -> pos(hero).set(5, 9, 1),
            hero -> hero.getComponent(HealthComponent.class).orElseThrow().set(0),
            hero -> hero.addComponent(HiddenComponent.class, new HiddenComponent()),
            hero -> world.despawn(hero));
        for (var doing : doings) {
            open();
            var brute = brute(3, 5);
            var hero = hero(7, 5);
            hero(4, 10);
            ticks(10);
            var end = new Vector3(rush(brute).end);
            doing.accept(hero);
            ticks(WINDUP - 10);
            assertEquals(new Vector3(3, 5, 1), pos(brute));
            assertEquals(end, rush(brute).end);
            finish(brute);
            assertEquals(end.x, pos(brute).x, 0.1f);
            assertEquals(end.y, pos(brute).y, 0.1f);
        }
    }

    @Test
    void aHeroWhoStepsAsideOnceTheLineShowsIsNotHit() {
        open();
        brute(3, 5);
        var hero = hero(7, 5);
        ticks(1);
        // Half a second to notice it, then the slowest hero's walk.
        ticks(30);
        for (int i = 0; i < WINDUP - 31; i++) {
            pos(hero).y += 3.5f * TICK;
            ticks(1);
        }
        ticks(40);
        assertEquals(0, lost(hero));
    }

    @Test
    void aHeroCannotSlipThroughBetweenTwoTicks() {
        // So fast that a tick passes more than a tile.
        for (float speed : new float[]{12, 40, 100}) {
            for (float f = 5; f < 6; f += 0.09f) {
                open();
                rusher(3, 5, new Rush(2, 6, 0.1f, speed, 2, 1, 10));
                var hero = hero(f, 5);
                // Too few for it to walk up and strike.
                ticks(60);
                assertEquals(DAMAGE, lost(hero), 1e-6, speed + " tiles per second at " + f);
            }
        }
    }

    @Test
    void aWallCutsTheLineShortAndStopsIt() {
        on("...........", ".......3...", "...........");
        var brute = brute(2, 1);
        hero(5, 1);
        ticks(1);
        assertEquals(6.15f, rush(brute).end.x, 0.06f);
        var end = new Vector3(rush(brute).end);
        finish(brute);
        assertEquals(end.x, pos(brute).x, 0.05f);
        assertTrue(Collision.fits(level, Hitbox.ACTOR, pos(brute).x, pos(brute).y, pos(brute).z, 0));
    }

    @Test
    void itDoesNotStartWithoutAClearWayNorTooNearNorTooFar() {
        on("...........", "....3......", "...........");
        var hidden = brute(2, 1);
        hero(6, 1);
        ticks(1);
        assertFalse(rush(hidden).announced(), "a wall between them");

        for (float f : new float[]{1.9f, 6.1f}) {
            open();
            var brute = rusher(3, 5, RUSH);
            var hero = hero(3 + f, 5);
            // Angry, so it goes for it whatever the distance.
            brute.getComponent(AggroComponent.class).orElseThrow().provoke(hero);
            ticks(1);
            assertFalse(rush(brute).announced(), f + " tiles away");
        }
    }

    @Test
    void itRushesAtHeroesOnly() {
        open();
        var brute = brute(3, 5);
        var pet = foe(6, 5);
        hero(3, 0.5f);
        ticks(1);
        assertFalse(rush(brute).announced(), "a pet is nearest");
        world.despawn(pet);
        ticks(1);
        assertTrue(rush(brute).announced());
    }

    @Test
    void aTauntedBruteRushesAtItsTaunterButDoesNotTurnOnceItWindsUp() {
        open();
        var brute = brute(8, 5);
        var near = hero(8, 7.5f);
        var taunter = hero(12, 5);
        var aggro = brute.getComponent(AggroComponent.class).orElseThrow();
        aggro.taunt(taunter, 5);
        ticks(1);
        assertEquals(14, rush(brute).end.x, 0.1f);
        aggro.taunt(near, 5);
        ticks(WINDUP / 2);
        assertEquals(14, rush(brute).end.x, 0.1f);
        assertEquals(8, pos(brute).x, 1e-6f);
        finish(brute);
        assertEquals(14, pos(brute).x, 0.1f);
        assertSame(near, aggro.target);
    }

    @Test
    void aHerosHitFromBehindInterruptsItAndTheCooldownStarts() {
        open();
        var brute = brute(3, 5);
        var hero = hero(6, 5);
        ticks(30);
        assertTrue(rush(brute).announced());
        hit(hero, brute, 1, 0);
        assertFalse(rush(brute).announced(), "its line is gone at once");
        ticks(1);
        assertFalse(brute.hasComponent(CommittedComponent.class));
        assertFalse(brute.hasComponent(ImmovableComponent.class));

        ticks(Math.round(RUSH.cooldown() / TICK) - 30);
        assertEquals(RushComponent.Phase.READY, rush(brute).phase);
        assertTrue(rush(brute).cooldown > 0);
        assertTrue(lost(hero) > 0 && lost(hero) % STRIKE == 0, "back to its strikes: " + lost(hero));
    }

    @Test
    void nothingElseInterruptsIt() {
        open();
        var brute = brute(3, 5);
        var hero = hero(6, 5);
        ticks(2);
        hit(hero, brute, -1, 0);
        assertTrue(rush(brute).announced(), "from the front");
        hits.followUp(hero, brute, new Hit(1, false, Hit.Kind.MAGIC), new Vector2(), 0);
        assertTrue(rush(brute).announced(), "from no side, as thorns");
        var pet = foe(1, 5).addComponent(FollowOwnerComponent.class, new FollowOwnerComponent(hero, null, 10));
        hit(pet, brute, 1, 0);
        assertTrue(rush(brute).announced(), "a pet from behind");
        world.despawn(pet);

        brute.getComponent(PerksComponent.class).orElseThrow().add("block", new Perk() {
            @Override
            public Hit incoming(Entity self, Entity attacker, Hit hit, Vector2 away) {
                return hit.block();
            }
        });
        hits.followUp(hero, brute, new Hit(1, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        assertTrue(rush(brute).announced(), "blocked");
        brute.getComponent(PerksComponent.class).orElseThrow().remove("block");

        ticks(WINDUP);
        assertEquals(RushComponent.Phase.RUNNING, rush(brute).phase);
        hits.followUp(hero, brute, new Hit(1, false, Hit.Kind.MELEE), new Vector2(1, 0), 0);
        assertEquals(RushComponent.Phase.RUNNING, rush(brute).phase, "too late");
    }

    @Test
    void onlyARushThatSaysSoCanBeInterrupted() {
        open();
        var boss = rusher(3, 5, RUSH.unstoppable());
        var hero = hero(6, 5);
        ticks(30);
        hit(hero, boss, 1, 0);
        assertTrue(rush(boss).announced());
    }

    @Test
    void killingItEndsIt() {
        for (int when : new int[]{20, WINDUP + 5}) {
            open();
            var brute = brute(3, 5);
            var hero = hero(8.5f, 5);
            ticks(when);
            assertTrue(rush(brute).announced());
            brute.getComponent(HealthComponent.class).orElseThrow().set(0);
            ticks(1);
            assertFalse(brute.hasComponent(RushComponent.class));
            float f = pos(brute).x;
            ticks(20);
            assertEquals(f, pos(brute).x, 1e-6f);
            assertEquals(0, lost(hero));
        }
    }

    @Test
    void noPushMovesItWhileItWindsUpOrRunsAndOneDoesAgainAfterwards() {
        open();
        var brute = brute(3, 5);
        var hero = hero(6, 5);
        ticks(5);
        var end = new Vector3(rush(brute).end);
        hit(hero, brute, 0, 1);
        ticks(20);
        assertEquals(new Vector3(3, 5, 1), pos(brute));
        ticks(WINDUP - 20);
        assertEquals(RushComponent.Phase.RUNNING, rush(brute).phase);
        hits.followUp(hero, brute, new Hit(1, false, Hit.Kind.MELEE), new Vector2(0, 1), 2);
        finish(brute);
        assertEquals(end.x, pos(brute).x, 1e-3f);
        assertEquals(end.y, pos(brute).y, 1e-3f);

        float g = pos(brute).y;
        hits.followUp(hero, brute, new Hit(1, false, Hit.Kind.MELEE), new Vector2(0, 1), 2);
        ticks(1);
        assertTrue(pos(brute).y > g + 0.1f);
    }

    @Test
    void aMobNothingEverPushesStaysSo() {
        open();
        var boss = rusher(3, 5, RUSH);
        boss.addComponent(ImmovableComponent.class, new ImmovableComponent());
        hero(6, 5);
        ticks(1);
        assertTrue(rush(boss).announced());
        finish(boss);
        assertTrue(boss.hasComponent(ImmovableComponent.class));
    }

    @Test
    void itNeitherStrikesNorWalksMeanwhileAndDoesBothAfterwards() {
        open();
        var brute = brute(3, 5);
        var hero = hero(6, 5);
        ticks(1);
        // Right in front of it, where it would strike.
        pos(hero).set(4, 6, 1);
        var strike = brute.getComponent(StrikeComponent.class).orElseThrow();
        while (rush(brute).announced()) {
            assertFalse(strike.windingUp());
            ticks(1);
        }
        assertEquals(0, lost(hero));
        assertFalse(brute.hasComponent(CommittedComponent.class));
        float f = pos(brute).x;
        ticks(30);
        assertTrue(pos(brute).x < f, "walks back to the hero");
        ticks(400);
        assertEquals(0, lost(hero) % STRIKE);
        assertTrue(lost(hero) > 0, "and strikes it");
    }

    @Test
    void itRushesAgainOnlyAfterItsCooldown() {
        open();
        var rng = new SplittableRandom(3);
        var brute = brute(9, 5);
        var hero = hero(13, 5);
        var starts = new ArrayList<Integer>();
        boolean before = false;
        for (int tick = 0; tick < 60 * 40; tick++) {
            // Never near enough to be struck.
            if (!rush(brute).announced()) pos(hero).set(pos(brute).x > 10 ? pos(brute).x - 4 : pos(brute).x + 4, 5 + rng.nextInt(2), 1);
            ticks(1);
            if (rush(brute).announced() && !before) starts.add(tick);
            before = rush(brute).announced();
        }
        assertTrue(starts.size() >= 3, "" + starts);
        for (int i = 1; i < starts.size(); i++) assertTrue(starts.get(i) - starts.get(i - 1) >= 600, "" + starts);
    }

    @Test
    void whileItsTimeStandsStillSoDoesTheRush() {
        open();
        var brute = brute(3, 5);
        hero(8.5f, 5);
        ticks(WINDUP + 10);
        var at = new Vector3(pos(brute));
        assertTrue(at.x > 3.5f);
        brute.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        ticks(60);
        assertEquals(at, pos(brute));
        brute.removeComponent(TimeStoppedComponent.class);
        finish(brute);
        assertEquals(9, pos(brute).x, 1e-3f);
    }

    @Test
    void dodgesBlocksAndShieldsWorkAsAgainstAnyBlow() {
        open();
        brute(3, 5);
        var dodger = hero(6, 5);
        dodger.getComponent(StatsComponent.class).orElseThrow().with(Stat.DODGE_CHANCE, 1);
        var shielded = hero(7, 5.2f).addComponent(AbsorbComponent.class, new AbsorbComponent(20, 60));
        var guard = hero(8, 5);
        var aim = new AimComponent();
        // Straight at the brute, as a player holds it.
        aim.dir.set(-1, 0);
        guard.addComponent(AimComponent.class, aim)
            .addComponent(PerksComponent.class, new PerksComponent(List.of(new FrontBlock(120))));
        var turned = hero(8.5f, 5);
        var away = new AimComponent();
        away.dir.set(1, 0);
        turned.addComponent(AimComponent.class, away)
            .addComponent(PerksComponent.class, new PerksComponent(List.of(new FrontBlock(120))));
        ticks(WINDUP + 60);
        assertEquals(0, lost(dodger));
        assertEquals(6, pos(dodger).x, 1e-6f, "not pushed either");
        assertEquals(DAMAGE - 20, lost(shielded), 1e-6);
        assertEquals(0, lost(guard));
        assertEquals(8, pos(guard).x, 1e-6f);
        assertEquals(DAMAGE, lost(turned), 1e-6);
    }

    @Test
    void itTellsWhatItRanIntoOrThatItRanItsLength() {
        var stops = new ArrayList<RushEnd.Stop>();
        on(OPEN, OPEN, OPEN);
        var boss = rusher(2, 1, RUSH.endingWith(stops::add));
        hero(5, 1);
        ticks(WINDUP + 40);
        assertEquals(1, stops.size());
        assertNull(stops.getFirst().ranInto());
        assertSame(boss, stops.getFirst().mob());

        // Behind a pillar, which a rush through cover runs into.
        stops.clear();
        on("...........", ".....3.....", "...........");
        var second = rusher(2, 1, RUSH.throughCover().endingWith(stop -> {
            // Free by now, so whoever listens may hold it again.
            assertFalse(stop.mob().hasComponent(CommittedComponent.class));
            stop.mob().addComponent(CommittedComponent.class, new CommittedComponent());
            stops.add(stop);
        }));
        var hero = hero(7, 1);
        ticks(WINDUP + 40);
        assertEquals(new GridPoint2(5, 1), stops.getFirst().ranInto());
        assertEquals(0, lost(hero));
        var at = new Vector3(pos(second));
        ticks(60 * 15);
        assertEquals(at, pos(second), "held where it stopped");
        assertEquals(1, stops.size());
    }

    @Test
    void itHopsALedgeInItsWayAndHitsWhoStandsThere() {
        on("P.....111111..", "......111111..", "......111111..");
        var brute = brute(3, 1);
        var hero = hero(7, 1);
        ticks(1);
        assertEquals(2, rush(brute).end.z, 1e-3f);
        assertEquals(9, rush(brute).end.x, 1e-3f);
        finish(brute);
        assertEquals(9, pos(brute).x, 1e-3f);
        assertEquals(2, pos(brute).z, 1e-3f);
        assertEquals(DAMAGE, lost(hero), 1e-6);
    }

    @Test
    void neverLeavesItsLineNorEndsInAWallInARoomFullOfBumps() {
        int ran = 0;
        for (int seed = 0; seed < 150; seed++) {
            var rng = new SplittableRandom(seed);
            var rows = new String[12];
            for (int g = 0; g < rows.length; g++) {
                var row = new StringBuilder();
                for (int f = 0; f < 12; f++) row.append("........aa11233".charAt(rng.nextInt(15)));
                rows[g] = row.toString();
            }
            on(rows);
            int f = 2 + rng.nextInt(8), g = 2 + rng.nextInt(8);
            var brute = rusher(f, g, RUSH.throughCover());
            pos(brute).z = level.top(f, g);
            double angle = rng.nextDouble(Math.PI * 2);
            var hero = hero(f + 3 * (float) Math.cos(angle), g + 3 * (float) Math.sin(angle));
            brute.getComponent(ChaseAIComponent.class).orElseThrow().chasing = true;
            ticks(1);
            if (!rush(brute).announced()) continue;
            ran++;
            world.despawn(hero);
            var from = new Vector3(pos(brute));
            var end = new Vector3(rush(brute).end);
            var dir = new Vector2(rush(brute).dir);
            while (rush(brute).announced()) {
                assertEquals(0, dir.crs(pos(brute).x - from.x, pos(brute).y - from.y), 1e-2f, "off its line, seed " + seed);
                assertTrue(Collision.fits(level, Hitbox.ACTOR, pos(brute).x, pos(brute).y, pos(brute).z, 0), "in a wall, seed " + seed);
                if (rush(brute).left == 0) assertEquals(0, pos(brute).dst(end), 1e-2f, "where the line ends, seed " + seed);
                ticks(1);
            }
            assertTrue(Combat.alive(brute));
        }
        assertTrue(ran > 75, ran + " ran");
    }
}
