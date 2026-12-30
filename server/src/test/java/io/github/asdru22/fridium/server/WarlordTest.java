package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Crash;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.RushEnd;
import io.github.asdru22.fridium.components.ai.CalledComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.RushComponent;
import io.github.asdru22.fridium.components.combat.SlamComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StunnedComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The Orc Warlord in his arena, everything of a match around him: his pillars are at 8 and 16 on both axes, he starts
 * in the middle.
 */
class WarlordTest {
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());
    private static final int DEPTH = 5;
    private final HitResolver hits = new HitResolver(new SplittableRandom(1));

    private static BossFight fight(HeroClass... heroes) {
        var fight = new BossFight(ROOMS, DEPTH, heroes);
        // Out of his sight, so nothing starts before a test wants it to.
        for (int c = 1; c <= heroes.length; c++) BossFight.pos(fight.hero(c)).set(1.5f + c * 0.7f, 1.5f, 1);
        return fight;
    }

    private static void ticks(BossFight fight, float seconds) {
        for (int i = 0; i < seconds * Network.TICK_RATE; i++) fight.match.tick(Network.TICK);
    }

    private static boolean has(Entity e, EffectDef effect) {
        return e.getComponent(EffectsComponent.class).orElseThrow().active().stream().anyMatch(a -> a.def == effect);
    }

    private static void topple(BossFight fight, int count) {
        for (var at : Pillars.standing(fight.level).subList(0, count))
            assertTrue(fight.match.changer().change(fight.match.world(), Pillars.fall(fight.level, at.x, at.y)));
    }

    /**
     * What a blow of 100 costs {@code boss}, coming from {@code from} tiles to his front (behind him if negative).
     */
    private double blow(Entity boss, int from) {
        boss.removeComponent(InvulnerableComponent.class);
        var facing = boss.getComponent(FacingComponent.class).orElseThrow().direction;
        var health = BossFight.health(boss);
        double before = health.current();
        hits.land(null, boss, new Hit(100, false, Hit.Kind.MELEE),
            new Vector2(-facing.worldF, -facing.worldG).nor().scl(Math.signum(from)), 0);
        return before - health.current();
    }

    /**
     * Stands him at (f, g), ready to charge and to do nothing else, at the hero with connection 1.
     */
    private static void ready(BossFight fight, float f, float g, float heroF, float heroG) {
        var boss = fight.boss();
        BossFight.pos(boss).set(f, g, 1);
        BossFight.pos(fight.hero(1)).set(heroF, heroG, 1);
        boss.getComponent(RushComponent.class).orElseThrow().cooldown = 0;
        boss.getComponent(SlamComponent.class).orElseThrow().cooldown = 1000;
        boss.getComponent(ReinforcementsComponent.class).orElseThrow().cooldown = 1000;
    }

    @Test
    void aPillarStandingArmorsHisFrontAndNoneEnragesHim() {
        var fight = fight(HeroClass.PALADIN);
        var boss = fight.boss();
        ticks(fight, 0.1f);
        assertTrue(has(boss, Effects.ARMORED));
        double front = blow(boss, 1), back = blow(boss, -1);
        assertEquals(100 * 100 / 110.0, back, 1e-6, "only his defense");
        assertEquals(0.35 * back, front, 1e-6, "little, but never nothing");
        var stats = boss.getComponent(StatsComponent.class).orElseThrow();
        double damage = stats.value(Stat.DAMAGE), speed = stats.value(Stat.MOVE_SPEED);

        topple(fight, 3);
        ticks(fight, 0.1f);
        assertTrue(has(boss, Effects.ARMORED), "one is enough");
        assertFalse(has(boss, Effects.ENRAGED));

        topple(fight, 1);
        ticks(fight, 0.1f);
        assertFalse(has(boss, Effects.ARMORED));
        assertTrue(has(boss, Effects.ENRAGED));
        assertEquals(back, blow(boss, 1), 1e-6, "his front is bare");
        assertTrue(stats.value(Stat.DAMAGE) > damage);
        assertTrue(stats.value(Stat.MOVE_SPEED) > speed);
        ticks(fight, 30);
        assertTrue(has(boss, Effects.ENRAGED), "for good");
    }

    @Test
    void aChargeIntoAPillarBringsItDownAndStunsHimForAWhile() {
        var fight = fight(HeroClass.PALADIN);
        ready(fight, 8, 12, 8, 18);
        var boss = fight.boss();
        double health = BossFight.health(fight.hero(1)).current();
        for (int i = 0; i < 5 * 60 && !boss.hasComponent(StunnedComponent.class); i++) fight.match.tick(Network.TICK);
        assertTrue(boss.hasComponent(StunnedComponent.class));
        assertFalse(Pillars.stands(fight.level, 8, 16));
        assertEquals(3, Pillars.standing(fight.level).size());
        assertEquals(health, BossFight.health(fight.hero(1)).current(), "the pillar was cover");
        assertTrue(fight.match.takeSaveDue(), "a fallen pillar is saved at once");

        assertEquals(1.5 * 100 * 100 / 110.0, blow(boss, 1), 1e-6, "guard down, and hurt more");
        var at = BossFight.pos(boss).cpy();
        // The hero away from what he does next.
        ticks(fight, 4);
        assertTrue(boss.hasComponent(StunnedComponent.class));
        assertEquals(at, BossFight.pos(boss));
        for (int i = 0; i < 2 * 60 && boss.hasComponent(StunnedComponent.class); i++) fight.match.tick(Network.TICK);
        assertFalse(boss.hasComponent(StunnedComponent.class));
        assertFalse(has(boss, Effects.STUNNED));
        ticks(fight, 1.5f);
        assertNotEquals(at, BossFight.pos(boss), "he is back");
    }

    @Test
    void enragedHeWarnsOfAChargeForLess() {
        for (boolean enraged : new boolean[]{false, true}) {
            var fight = fight(HeroClass.PALADIN);
            if (enraged) topple(fight, 4);
            ticks(fight, 0.1f);
            ready(fight, 6, 12, 2, 12);
            var rush = fight.boss().getComponent(RushComponent.class).orElseThrow();
            for (int i = 0; i < 60 && !rush.announced(); i++) fight.match.tick(Network.TICK);
            assertEquals((enraged ? 0.5f : 0.7f) + Network.DRAWN_LATE, rush.windup, 1e-6);
        }
    }

    @Test
    void aChargeIntoAWallDoesNothing() {
        var fight = fight(HeroClass.PALADIN);
        ready(fight, 6, 12, 2, 12);
        var boss = fight.boss();
        ticks(fight, 0.1f);
        var rush = boss.getComponent(RushComponent.class).orElseThrow();
        assertTrue(rush.announced());
        BossFight.pos(fight.hero(1)).set(2, 20, 1);
        for (int i = 0; i < 5 * 60 && rush.announced(); i++) {
            fight.match.tick(Network.TICK);
            assertFalse(boss.hasComponent(StunnedComponent.class));
        }
        assertFalse(rush.announced());
        assertTrue(BossFight.pos(boss).x < 2.5f, "he ran up to the wall");
        ticks(fight, 0.1f);
        assertFalse(has(boss, Effects.STUNNED));
        assertFalse(boss.hasComponent(CommittedComponent.class));
        assertEquals(4, Pillars.standing(fight.level).size());
    }

    /**
     * Two bosses reach one pillar in one tick, or something else brought it down as he ran.
     */
    @Test
    void aPillarFallsOnceAndStunsOnlyWhoBroughtItDown() {
        var fight = fight(HeroClass.PALADIN);
        var first = fight.boss();
        var second = EnemySpawner.spawn(fight.match.world(), Enemies.ORC_WARLORD, 14, 12);
        var crash = new Crash(Effects.STUNNED, 5);
        var pillar = new GridPoint2(8, 16);
        for (var mob : List.of(first, second))
            crash.ended(new RushEnd.Stop(fight.match.world(), fight.match.hits(), mob, pillar));
        assertEquals(3, Pillars.standing(fight.level).size());
        ticks(fight, 0.1f);
        assertTrue(first.hasComponent(StunnedComponent.class));
        assertFalse(second.hasComponent(StunnedComponent.class));
        assertFalse(second.hasComponent(CommittedComponent.class));
        crash.ended(new RushEnd.Stop(fight.match.world(), fight.match.hits(), second, null));
        crash.ended(new RushEnd.Stop(fight.match.world(), fight.match.hits(), second, new GridPoint2(-1, 99)));
        ticks(fight, 0.1f);
        assertFalse(second.hasComponent(StunnedComponent.class));
    }

    @Test
    void heroesBesideAndOnAPillarThatFallsStandOnTheFloor() {
        var fight = fight(HeroClass.PALADIN, HeroClass.ARCHER);
        ready(fight, 8, 12, 8, 17);
        BossFight.pos(fight.hero(2)).set(8, 16, fight.level.top(8, 16));
        for (int i = 0; i < 5 * 60 && Pillars.stands(fight.level, 8, 16); i++) fight.match.tick(Network.TICK);
        assertFalse(Pillars.stands(fight.level, 8, 16));
        for (int c = 1; c <= 2; c++) {
            Asks.input(fight.match, c, new Protocol.Input());
        }
        ticks(fight, 1);
        assertEquals(1, BossFight.pos(fight.hero(1)).z, 1e-3);
        assertEquals(1, BossFight.pos(fight.hero(2)).z, 1e-3);
        assertFalse(BossFight.health(fight.hero(2)).isDead());
    }

    private static List<Entity> called(BossFight fight) {
        var called = new ArrayList<Entity>();
        fight.match.world().eachEntity(CalledComponent.class, (e, c) -> {
            if (!BossFight.health(e).isDead()) called.add(e);
        });
        return called;
    }

    @Test
    void heCallsAFewAtATimeWhoGiveNothingAndDieWithHim() {
        var fight = fight(HeroClass.PALADIN, HeroClass.ARCHER);
        // Near enough for him to notice, and hurt by nobody.
        for (int c = 1; c <= 2; c++) BossFight.pos(fight.hero(c)).set(12 + c, 4, 1);
        int most = 0, before = 0, calls = 0;
        for (int i = 0; i < 90 * Network.TICK_RATE; i++) {
            fight.match.tick(Network.TICK);
            for (int c = 1; c <= 2; c++) BossFight.health(fight.hero(c)).set(1000);
            int now = called(fight).size();
            if (now > before) calls++;
            before = now;
            most = Math.max(most, now);
            // One dies now and then, so he calls again.
            if (i % (20 * Network.TICK_RATE) == 0 && now > 0) {
                var one = BossFight.health(called(fight).getFirst());
                one.hurt(one.current());
            }
        }
        assertEquals(3, most, "2, and 1 for the second hero");
        assertTrue(calls >= 2, calls + " calls");
        var living = called(fight);
        assertFalse(living.isEmpty());
        for (var orc : living) {
            assertFalse(orc.hasComponent(LootComponent.class));
            assertFalse(orc.hasComponent(XpDropComponent.class));
            assertFalse(orc.hasComponent(PlacedComponent.class));
        }

        assertTrue(onward(fight).shut);
        var boss = BossFight.health(fight.boss());
        boss.hurt(boss.current());
        ticks(fight, 0.1f);
        assertTrue(called(fight).isEmpty(), "they die with him");
        assertFalse(onward(fight).shut);
    }

    private static DoorComponent onward(BossFight fight) {
        return fight.match.world().find(DoorComponent.class, TransformComponent.class, (e, door, at) -> RoomId.spine(DEPTH + 1).equals(door.to))
            .orElseThrow().getComponent(DoorComponent.class).orElseThrow();
    }

    @Test
    void calledOnesDoNotKeepTheWayShut() {
        var fight = fight(HeroClass.PALADIN);
        var boss = BossFight.health(fight.boss());
        var orc = EnemySpawner.spawn(fight.match.world(), Enemies.ORC, 14, 12);
        ticks(fight, 0.1f);
        assertTrue(onward(fight).shut);
        boss.hurt(boss.current());
        ticks(fight, 0.1f);
        assertFalse(BossFight.health(orc).isDead());
        assertFalse(onward(fight).shut);
    }

    /**
     * Wherever he ended up with nobody near: after a while he is back in the middle, never held.
     */
    @Test
    void whoNobodyFightsGoesHome() {
        var fight = fight(HeroClass.PALADIN);
        ready(fight, 21, 21, 2.2f, 1.5f);
        boolean home = false;
        for (int i = 0; i < 60 * Network.TICK_RATE && !home; i++) {
            fight.match.tick(Network.TICK);
            home = BossFight.pos(fight.boss()).dst(12, 12, 1) < 0.5f;
        }
        assertTrue(home);
        assertFalse(fight.boss().hasComponent(StunnedComponent.class));
    }

    /**
     * What {@code /summon} makes of him on maps with no pillars, no doors and hardly any floor.
     */
    @Test
    void anywhereElseHeIsEnragedAndNothingThrows() {
        for (var level : List.of(
            Level.parse("P........", ".........", "........."),
            Level.parse("P."),
            Level.parse("#####", "#P.3#", "#2..#", "#####"),
            Level.testRoom())) {
            var outbox = new RecordingOutbox(1);
            var room = new Room(1);
            assertTrue(room.join(1, "pc", "Ann").isEmpty());
            room.pick(1, HeroClass.PALADIN);
            assertTrue(room.start(1));
            var party = Party.fresh(room, null, new MemorySaveStore(), "game", 7, () -> 1000);
            party.bind(1);
            var id = RoomId.spine(1);
            var match = new Match(Place.room(id, level, party.route(1)), party.levelState(id), PartySize.SOLO, outbox,
                new SplittableRandom(1), party.record());
            match.enter(1, party.players().get(1));
            for (int i = 0; i < 2; i++) {
                var command = new Protocol.Command();
                command.line = "summon orc_warlord";
                match.handle(1, command);
            }
            var hero = BossFight.health(party.players().get(1).hero);
            for (int i = 0; i < 60 * Network.TICK_RATE; i++) {
                match.tick(Network.TICK);
                hero.set(hero.max());
            }
            var bosses = new ArrayList<Entity>();
            match.world().eachEntity(BossComponent.class, (e, b) -> bosses.add(e));
            assertEquals(2, bosses.size());
            for (var boss : bosses) {
                assertTrue(has(boss, Effects.ENRAGED));
                assertFalse(has(boss, Effects.ARMORED));
                assertTrue(boss.hasComponent(RushComponent.class), "all his attacks, also against one");
                assertTrue(boss.hasComponent(SlamComponent.class));
                assertTrue(boss.hasComponent(ReinforcementsComponent.class));
            }
            assertTrue(hero.current() > 0);
        }
    }

    private static Entity chest(BossFight fight) {
        return fight.match.world().first(ChestComponent.class).orElseThrow();
    }

    /**
     * Chests in what player {@code c} is sent now.
     */
    private static long chestsSeen(BossFight fight, int c) {
        return seen(fight, c, Props.CHEST);
    }

    private static long seen(BossFight fight, int c, PropDef prop) {
        fight.outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) fight.match.tick(Network.TICK);
        return Arrays.stream(fight.outbox.to(c, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> SentProps.is(e, prop)).count();
    }

    private static void open(BossFight fight, int c, int id) {
        var click = new Protocol.Interact();
        click.id = id;
        fight.match.handle(c, click);
        fight.match.tick(Network.TICK);
    }

    @Test
    void hisChestIsThereOnceHeIsDeadForEachPlayerOnce() {
        var fight = fight(HeroClass.PALADIN, HeroClass.ARCHER);
        var chest = chest(fight).getComponent(ChestComponent.class).orElseThrow();
        assertSame(LootTables.BOSS_CHEST, chest.table);
        var at = BossFight.pos(chest(fight));
        for (int c = 1; c <= 2; c++) BossFight.pos(fight.hero(c)).set(at.x, at.y, 1);
        assertEquals(0, chestsSeen(fight, 1), "hidden");
        int id = chest(fight).getComponent(NetIdComponent.class)
            .map(NetIdComponent::id).orElse(-1);
        for (int guess = 0; guess < 50; guess++) open(fight, 1, guess);
        open(fight, 1, id);
        assertTrue(chest.openedBy.isEmpty(), "whoever asks for it anyway");

        var boss = BossFight.health(fight.boss());
        boss.hurt(boss.current());
        fight.match.tick(Network.TICK);
        assertEquals(1, chestsSeen(fight, 1));
        id = chest(fight).getComponent(NetIdComponent.class).orElseThrow().id();
        open(fight, 1, id);
        assertEquals(1, chest.openedBy.size);
        assertEquals(0, chestsSeen(fight, 1), "gone for who opened it");
        assertEquals(1, chestsSeen(fight, 2));
        open(fight, 1, id);
        assertEquals(1, chest.openedBy.size);
        open(fight, 2, id);
        assertEquals(2, chest.openedBy.size);
    }

    @Test
    void theDruidIsHiddenAndRefusesWhileHeLivesAndIsThereOnceHeIsDead() {
        var fight = fight(HeroClass.PALADIN);
        var druid = fight.match.world().first(NpcComponent.class).orElseThrow();
        var at = BossFight.pos(druid);
        BossFight.pos(fight.hero(1)).set(at.x, at.y, 1);
        assertEquals(0, seen(fight, 1, Props.NPC), "hidden");
        for (int guess = 0; guess < 50; guess++) open(fight, 1, guess);
        druid.getComponent(NetIdComponent.class).ifPresent(id -> open(fight, 1, id.id()));
        assertFalse(fight.hero(1).hasComponent(VisitComponent.class), "whoever asks for him anyway");

        var boss = BossFight.health(fight.boss());
        boss.hurt(boss.current());
        fight.match.tick(Network.TICK);
        assertEquals(1, seen(fight, 1, Props.NPC));
        open(fight, 1, druid.getComponent(NetIdComponent.class).orElseThrow().id());
        assertTrue(fight.hero(1).hasComponent(VisitComponent.class));
        assertEquals(Npcs.DRUID.id(), fight.outbox.to(1, Protocol.NpcVisit.class).getLast().kind);
    }
}
