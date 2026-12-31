package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.command.Param;
import io.github.asdru22.fridium.command.Syntaxes;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.heroes.HeroBaseStats;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Commands as they arrive: through {@link Matches}, from the host and from someone else.
 */
class CommandsTest {
    private static final int HOST = 1, GUEST = 2;
    private final RecordingOutbox outbox = new RecordingOutbox(HOST, GUEST);
    private final Room room = new Room(2);
    private final Party party = Party.fresh(room, null, null, "game", 7, () -> 0);
    private Matches matches;

    @BeforeEach
    void start() {
        room.join(HOST, "a", "Ann");
        room.join(GUEST, "b", "Bob");
        room.pick(HOST, HeroClass.PALADIN);
        room.pick(GUEST, HeroClass.ARCHER);
        assertTrue(room.start(HOST));
        party.bind(HOST);
        party.bind(GUEST);
        matches = new Matches(outbox, party, Level.parse("########", "#P.....#", "#......#", "########"), "start",
            new RoomCatalog(List.of(request -> Optional.empty())), new SplittableRandom(1));
        matches.start();
        outbox.clear();
    }

    private Protocol.CommandReply run(int connection, String line) {
        var command = new Protocol.Command();
        command.line = line;
        assertTrue(matches.handle(connection, command));
        return outbox.to(connection, Protocol.CommandReply.class).getLast();
    }

    private void ok(String line) {
        var reply = run(HOST, line);
        assertFalse(reply.failed, line + ": " + reply.text);
    }

    private HeroSheet sheet() {
        return party.players().get(HOST).sheet;
    }

    private <T extends Component> T body(Class<T> type) {
        return party.players().get(HOST).hero.getComponent(type).orElseThrow();
    }

    private List<Vector2> mobs() {
        var mobs = new ArrayList<Vector2>();
        matches.match().world().eachEntity(XpDropComponent.class, TransformComponent.class,
            (e, xp, t) -> mobs.add(new Vector2(t.pos.x, t.pos.y)));
        return mobs;
    }

    @Test
    void onlyTheHostMayUseThem() {
        assertEquals(Txt.COMMAND_HOST_ONLY, run(GUEST, "coin add 5").text);
        assertEquals(0, party.players().get(GUEST).sheet.progress().coins());
    }

    @Test
    void aBigMobNeedsRoomForItsSizeWhereItAppears() {
        var target = body(AimComponent.class).target;
        // The room is two tiles wide: enough in its middle, not beside a wall.
        target.set(3, 1.5f, Level.FLOOR_H);
        ok("summon orc_warlord");
        assertEquals(new Vector2(3, 1.5f), mobs().getLast());
        target.set(3, 2, Level.FLOOR_H);
        ok("summon orc_warlord");
        var hero = body(TransformComponent.class).pos;
        assertEquals(new Vector2(hero.x, hero.y), mobs().getLast());
        ok("summon orc");
        assertEquals(new Vector2(3, 2), mobs().getLast(), "an orc fits there");
    }

    @Test
    void mobsAppearWhereTheHeroAimsOrElseAtItsFeet() {
        body(AimComponent.class).target.set(4, 1, Level.FLOOR_H);
        ok("summon orc");
        assertEquals(List.of(new Vector2(4, 1)), mobs());
        body(AimComponent.class).target.set(-20, 1, Level.FLOOR_H);
        ok("summon orc_scout");
        var hero = body(TransformComponent.class).pos;
        assertEquals(new Vector2(hero.x, hero.y), mobs().getLast());
        ok("summon orc 5");
        assertEquals(7, mobs().size());
        for (var at : mobs()) assertFalse(at.x < 0.5f || at.y < 0.5f, "in a wall: " + at);
    }

    @Test
    void aSummonedEnemyShowsTheDepthOfItsRoom() {
        for (int depth : new int[]{1, 4}) {
            var id = RoomId.spine(depth);
            var match = new Match(Place.room(id, Level.parse("######", "#P...#", "######"), party.route(depth)),
                party.levelState(id), PartySize.SOLO, outbox, new SplittableRandom(1), party.record());
            match.enter(HOST, party.players().get(HOST));
            var command = new Protocol.Command();
            command.line = "summon orc_brute";
            match.handle(HOST, command);
            var brute = match.world().first(XpDropComponent.class).orElseThrow();
            assertEquals(depth, brute.getComponent(LevelComponent.class).orElseThrow().level);
        }
    }

    /**
     * The whole way of a mob ability: the party's size, the spawned mob, the server's system and the snapshot.
     */
    @Test
    void lancersSummonedCloseTogetherAreSentLinkedOncePerPair() {
        body(AimComponent.class).target.set(4, 1, Level.FLOOR_H);
        ok("summon orc_lancer");
        ok("summon orc_lancer");
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
        var lancers = Arrays.stream(outbox.to(HOST, Protocol.Snapshot.class).getLast().entities)
            .filter(s -> Enemies.ORC_LANCER.look().name().equals(s.look)).sorted(Comparator.comparingInt(s -> s.id)).toList();
        assertEquals(2, lancers.size());
        assertArrayEquals(new int[]{lancers.get(1).id}, lancers.get(0).links);
        assertNull(lancers.get(1).links);
    }

    /**
     * Summons {@code npc} beside the host's hero and clicks it; returns its network id.
     */
    private int visit(String npc) {
        var hero = body(TransformComponent.class).pos;
        body(AimComponent.class).target.set(hero.x + 1, hero.y, Level.FLOOR_H);
        ok("summon " + npc);
        matches.tick(Network.TICK);
        var interact = new Protocol.Interact();
        interact.id = matches.match().world().first(NpcComponent.class).orElseThrow()
            .getComponent(NetIdComponent.class).orElseThrow().id();
        matches.handle(HOST, interact);
        matches.tick(Network.TICK);
        var visit = outbox.to(HOST, Protocol.NpcVisit.class).getLast();
        assertEquals(interact.id, visit.npc);
        assertEquals(npc, visit.kind);
        return interact.id;
    }

    @Test
    void aSummonedMerchantSellsThoughItCameAfterThePartyMetTheOthers() {
        matches.tick(Network.TICK);
        ok("coin set 1000000");
        int merchant = visit("merchant");
        var stock = outbox.to(HOST, Protocol.StockState.class).getLast();
        assertTrue(stock.items.length > 0);
        var buy = new Protocol.BuyItem();
        buy.npc = merchant;
        buy.entry = 0;
        matches.handle(HOST, buy);
        assertEquals(1000000 - stock.prices[0], sheet().progress().coins());
        assertNull(outbox.to(HOST, Protocol.StockState.class).getLast().items[0]);
    }

    /**
     * Before the first tick, when the party has met no NPC yet.
     */
    @Test
    void aMerchantSummonedAtOnceSellsToo() {
        visit("merchant");
        assertTrue(outbox.to(HOST, Protocol.StockState.class).getLast().items.length > 0);
    }

    @Test
    void aSummonedEnchanterOpensItsWindow() {
        matches.tick(Network.TICK);
        visit("enchanter");
    }

    @Test
    void givesItemsUntilTheBagIsFull() {
        var id = Syntaxes.ITEM.options().getFirst();
        ok("give " + id + " 2");
        assertEquals(id, sheet().inventory().get(1).orElseThrow().def().id());
        ok("give " + id + " 20");
        assertEquals("18", run(HOST, "give " + id + " 20").args[2]);
        assertEquals(Txt.COMMAND_BAG_FULL, run(HOST, "give " + id).text);
        assertFalse(outbox.to(HOST, Protocol.InventoryState.class).isEmpty());
    }

    @Test
    void anItemIsGivenAtTheLevelNamedElseAtThatOfTheLoot() {
        var id = Syntaxes.ITEM.options().getFirst();
        ok("give " + id);
        assertEquals(1, sheet().inventory().get(0).orElseThrow().level());
        assertArrayEquals(new String[]{id, "7", "2"}, run(HOST, "give " + id + " 2 7").args);
        for (int cell = 1; cell <= 2; cell++) assertEquals(7, sheet().inventory().get(cell).orElseThrow().level());
        for (var wrong : List.of("0", "-1", "101", "x")) assertTrue(run(HOST, "give " + id + " 1 " + wrong).failed, wrong);
        assertTrue(sheet().inventory().isEmpty(3));
    }

    @Test
    void coinsNeverGoBelowNone() {
        ok("coin add 50");
        ok("coin remove 20");
        assertEquals(30, sheet().progress().coins());
        ok("coin remove 100");
        assertEquals(0, sheet().progress().coins());
        ok("coin set 7");
        assertEquals(7, outbox.to(HOST, Protocol.ProgressState.class).getLast().coins);
    }

    @Test
    void theLevelFollowsTheXpBothWaysWithItsSkillPoints() {
        int two = LevelCurve.xpToNext(0) + LevelCurve.xpToNext(1);
        ok("xp add " + (two + 3));
        assertEquals(2, sheet().progress().level());
        assertEquals(3, sheet().progress().xp());
        assertEquals(LevelRewards.skillPoints(2), sheet().skills().points());
        assertEquals(2, body(LevelComponent.class).level);
        ok("xp remove 4");
        assertEquals(1, sheet().progress().level());
        assertEquals(LevelCurve.xpToNext(1) - 1, sheet().progress().xp());
        assertEquals(LevelRewards.skillPoints(1), sheet().skills().points());
        assertEquals(1, body(LevelComponent.class).level);
        ok("xp set 1000000000");
        assertEquals(LevelCurve.MAX_LEVEL, sheet().progress().level());
        ok("xp set 0");
        assertEquals(0, sheet().progress().level());
        assertEquals(0, sheet().skills().points());
    }

    @Test
    void skillPointsAreSetAddedAndRemoved() {
        ok("skillpoints set 5");
        ok("skillpoints add 3");
        ok("skillpoints remove 1");
        assertEquals(7, outbox.to(HOST, Protocol.SkillState.class).getLast().points);
    }

    @Test
    void healthStaysBetweenOneAndTheMaximum() {
        var health = body(HealthComponent.class);
        ok("health set 0");
        assertEquals(1, health.current());
        ok("health add 9");
        assertEquals(10, health.current());
        ok("health remove 4");
        assertEquals(6, health.current());
        ok("health remove 1000");
        assertEquals(1, health.current());
        ok("health add 1000000");
        assertEquals(health.max(), health.current());
    }

    @Test
    void killingIsTheOneWayToDieAndCannotBeTakenBack() {
        var health = body(HealthComponent.class);
        ok("health kill");
        assertTrue(health.isDead());
        assertEquals(Txt.COMMAND_NO_HERO, run(HOST, "health set 10").text);
        matches.tick(1 / 60f);
        assertTrue(party.players().get(HOST).dead());
        assertEquals(Txt.COMMAND_NO_HERO, run(HOST, "health set 10").text);
    }

    @Test
    void effectsGetTheTimeAndStrengthAskedForAndAreCleared() {
        double plain = body(StatsComponent.class).value(Stat.DAMAGE);
        ok("effect give strength 12 2");
        assertEquals(plain * 1.5, body(StatsComponent.class).value(Stat.DAMAGE), 1e-3);
        ok("effect give strength 5");
        var active = body(EffectsComponent.class).active();
        assertEquals(1, active.size());
        assertEquals(5, active.getFirst().duration());
        assertEquals(1, active.getFirst().power());
        ok("effect give invisible");
        ok("effect clear strength");
        assertSame(Effects.INVISIBLE, active.getFirst().def);
        ok("effect clear");
        assertTrue(active.isEmpty());
        assertEquals(plain, body(StatsComponent.class).value(Stat.DAMAGE), 1e-3);
        assertEquals(Txt.COMMAND_NO_EFFECT, run(HOST, "effect clear").text);
    }

    @Test
    void aBaseStatIsSetAddedToAndResetWithSkillsAndItemsOnTop() {
        var stats = body(StatsComponent.class);
        double own = Heroes.PALADIN.stats().get(Stat.DAMAGE), worn = stats.value(Stat.DAMAGE) - own;
        ok("stats damage set 50");
        assertEquals(50 + worn, stats.value(Stat.DAMAGE), 1e-6);
        ok("stats damage add 2.5");
        ok("stats damage add -10");
        assertEquals(42.5 + worn, stats.value(Stat.DAMAGE), 1e-6);
        var told = outbox.to(HOST, Protocol.BaseStatState.class).getLast();
        assertArrayEquals(new Stat[]{Stat.DAMAGE}, told.stats);
        assertArrayEquals(new float[]{42.5f}, told.values);
        var reply = run(HOST, "stats damage reset");
        assertEquals(List.of("damage", Param.Decimal.plain((float) own), Param.Decimal.plain((float) (own + worn))),
            List.of(reply.args));
        assertEquals(own + worn, stats.value(Stat.DAMAGE), 1e-6);
        assertEquals(0, outbox.to(HOST, Protocol.BaseStatState.class).getLast().stats.length);
    }

    @Test
    void theHealthMaximumFollowsItsBaseStat() {
        var health = body(HealthComponent.class);
        double before = health.max();
        ok("stats max_health add 1000");
        assertEquals(before + 1000, health.max(), 1e-6);
        ok("stats max_health reset");
        assertEquals(before, health.max(), 1e-6);
    }

    @Test
    void aBaseStatStaysWithinItsLimits() {
        ok("stats damage_taken set -100");
        assertEquals(-80, sheet().baseStats().get(Stat.DAMAGE_TAKEN));
        ok("stats luck set -5");
        assertEquals(-5, sheet().baseStats().get(Stat.LUCK));
        for (int i = 0; i < 2; i++) ok("stats defense add 100000");
        assertEquals(HeroBaseStats.MOST, sheet().baseStats().get(Stat.DEFENSE));
    }

    @Test
    void anAmountGoesWithEveryChangeButAReset() {
        for (var wrong : List.of("stats damage set", "stats damage add", "stats damage reset 5", "stats damage"))
            assertEquals(Txt.COMMAND_USAGE, run(HOST, wrong).text, wrong);
        assertTrue(sheet().baseStats().changes().isEmpty());
    }

    @Test
    void aPlayerWithoutABodyKeepsItsSheetCommandsOnly() {
        matches.match().world().despawn(party.players().get(HOST).hero);
        matches.match().world().removeDespawned();
        assertEquals(Txt.COMMAND_NO_HERO, run(HOST, "summon orc").text);
        ok("coin add 1");
        ok("stats damage set 5");
    }
}
