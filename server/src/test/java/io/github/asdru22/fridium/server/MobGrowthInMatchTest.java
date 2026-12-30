package io.github.asdru22.fridium.server;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ai.CalledComponent;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootTable;
import io.github.asdru22.fridium.content.loot.LootTables;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Mobs of a deep room are tougher, hit harder, give more XP, drop loot and show the depth as their level: placed, summoned and after a reload alike.
 */
class MobGrowthInMatchTest {
    private static final int ANN = 1;
    private static final int DEPTH = 10;
    private static final MobGrowth DEEP = MobGrowth.atDepth(DEPTH);
    private static final String[] ROOM = {"######", "#P..O#", "######"};
    private final RecordingOutbox outbox = new RecordingOutbox(ANN);
    private final MemorySaveStore store = new MemorySaveStore();

    private static Party seated(Party party, Room room) {
        assertTrue(room.join(ANN, "ann-pc", "Ann").isEmpty());
        if (room.hero(ANN) == null) room.pick(ANN, HeroClass.PALADIN);
        assertTrue(room.start(ANN));
        party.bind(ANN);
        return party;
    }

    private Party fresh() {
        var room = new Room(1);
        return seated(Party.fresh(room, null, store, "game", 7, () -> 1000), room);
    }

    private Party reloaded(Party party) {
        party.save();
        var room = new Room(1);
        return seated(Party.restore(room, store, store.load("game"), () -> 1000), room);
    }

    private Match match(Party party, int depth, PartySize size) {
        var id = RoomId.spine(depth);
        var match = new Match(Place.room(id, Level.parse(ROOM), party.route(depth)), party.levelState(id), size,
            outbox, new SplittableRandom(1), party.record());
        match.enter(ANN, party.players().get(ANN));
        return match;
    }

    private static List<Entity> mobs(Match match) {
        var found = new ArrayList<Entity>();
        match.world().eachEntity(XpDropComponent.class, (e, xp) -> found.add(e));
        return found;
    }

    private static HealthComponent health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow();
    }

    private static int level(Entity e) {
        return e.getComponent(LevelComponent.class).orElseThrow().level;
    }

    private static void assertGrown(Entity orc, MobGrowth growth) {
        var def = Enemies.ORC.stats().newStats();
        var stats = orc.getComponent(StatsComponent.class).orElseThrow();
        assertEquals(def.value(Stat.MAX_HEALTH) * growth.health(), health(orc).max(), 1e-6);
        assertEquals(def.value(Stat.DAMAGE) * growth.damage(), stats.damage(false).orElseThrow(), 1e-6);
        assertEquals(growth.xp(), orc.getComponent(XpDropComponent.class).orElseThrow().factor, 1e-9);
        assertEquals(growth.level(), level(orc));
    }

    @Test
    void aMobGrowsWithTheDepthAndTheParty() {
        var match = match(fresh(), DEPTH, new PartySize(3));
        assertGrown(mobs(match).getFirst(), DEEP.tougher(new PartySize(3).mobHealth()));
    }

    @Test
    void aHurtMobComesBackWithTheSameGrowthAndItsShareOfHealth() {
        var party = fresh();
        var match = match(party, DEPTH, PartySize.SOLO);
        var orc = health(mobs(match).getFirst());
        orc.hurt(orc.max() * 0.6);
        match.capture();

        var back = mobs(match(reloaded(party), DEPTH, PartySize.SOLO)).getFirst();

        assertGrown(back, DEEP);
        assertEquals(0.4, health(back).current() / health(back).max(), 1e-6);
    }

    @Test
    void aSummonedMobTakesTheGrowthOfItsRoomAndTheDummyNone() {
        var party = fresh();
        var match = match(party, DEPTH, PartySize.SOLO);
        party.players().get(ANN).hero.getComponent(AimComponent.class).orElseThrow().target.set(new Vector2(2, 1));
        var before = mobs(match);
        for (var line : new String[]{"summon orc", "summon dummy"}) {
            var command = new Protocol.Command();
            command.line = line;
            match.handle(ANN, command);
        }
        var summoned = mobs(match);
        summoned.removeAll(before);

        assertEquals(2, summoned.size());
        assertGrown(summoned.getFirst(), DEEP);
        assertEquals(Enemies.DUMMY.stats().newStats().value(Stat.MAX_HEALTH), health(summoned.getLast()).max(), 1e-6);
        assertEquals(1, level(summoned.getLast()));
    }

    @Test
    void aBossAndWhomHeCallsShowTheDepthToo() {
        int depth = 5;
        var fight = new BossFight(RoomCatalog.ofRun(Depths.maps()), depth, HeroClass.PALADIN);
        assertEquals(depth, level(fight.boss()));

        // Near enough for him to notice.
        BossFight.pos(fight.hero(1)).set(13, 4, 1);
        fight.boss().getComponent(ReinforcementsComponent.class).orElseThrow().cooldown = 0;
        var called = new ArrayList<Entity>();
        for (int i = 0; i < 20 * Network.TICK_RATE && called.isEmpty(); i++) {
            fight.match.tick(Network.TICK);
            health(fight.hero(1)).set(1000);
            fight.match.world().eachEntity(CalledComponent.class, (e, by) -> called.add(e));
        }

        assertFalse(called.isEmpty());
        for (var orc : called) assertEquals(depth, level(orc));
    }

    @Test
    void mobsDropLootAtEveryDepthPlacedSummonedAndAfterAReload() {
        for (int depth : new int[]{1, 4, DEPTH}) {
            var party = fresh();
            var match = match(party, depth, PartySize.SOLO);
            party.players().get(ANN).hero.getComponent(AimComponent.class).orElseThrow().target.set(new Vector2(2, 1));
            var command = new Protocol.Command();
            command.line = "summon orc_scout";
            match.handle(ANN, command);
            assertEquals(2, mobs(match).size());
            for (var mob : mobs(match)) assertSame(LootTables.MOB, drops(mob));
            match.capture();
            assertSame(LootTables.MOB, drops(mobs(match(reloaded(party), depth, PartySize.SOLO)).getFirst()));
        }
    }

    private static LootTable drops(Entity mob) {
        return mob.getComponent(LootComponent.class).orElseThrow().table;
    }

    @Test
    void theLevelTheGameStartsOnHasNoDepth() {
        var party = fresh();
        var place = new Place(null, Level.parse(ROOM), new LinkedHashMap<>());
        var match = new Match(place, new LevelState(7), PartySize.SOLO, outbox, new SplittableRandom(1),
            party.record());
        assertGrown(mobs(match).getFirst(), MobGrowth.NONE);
        assertSame(LootTables.MOB, drops(mobs(match).getFirst()));
    }
}
