package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.ai.CalledComponent;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.components.combat.BossComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.ChestComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Placed;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.level.Pillars;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.route.Depths;
import io.github.asdru22.fridium.server.route.RoomCatalog;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The last depth of a zone as a party plays it, on the maps the game ships with: from the campfire room to the boss's
 * room, one-way, and on to the next depth.
 */
class BossCrossingTest {
    private static final int ANN = 1, BOB = 2;
    private static final long SEED = 7;
    private static final int DEPTH = Depths.last(SEED);
    private static final RoomId CAMPFIRE = RoomId.spine(DEPTH), BOSS = RoomId.boss(DEPTH),
        NEXT = RoomId.spine(DEPTH + 1);
    private static final RoomCatalog ROOMS = RoomCatalog.ofRun(Depths.maps());
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final MemorySaveStore store = new MemorySaveStore();
    private Party party;
    private Matches matches;

    /**
     * The party on the level the game starts on, whose door leads to the room it last reached.
     */
    private void begin(Party party, Room room) {
        for (int c : new int[]{ANN, BOB}) {
            assertTrue(room.join(c, "pc" + c, "p" + c).isEmpty());
            if (room.hero(c) == null) room.pick(c, HeroClass.values()[c]);
        }
        assertTrue(room.start(ANN));
        party.bind(ANN);
        party.bind(BOB);
        this.party = party;
        matches = new Matches(outbox, party, Level.parse("######", "#PD..#", "######"), "start", ROOMS,
            new SplittableRandom(1));
        matches.start();
    }

    /**
     * A party in the campfire room.
     */
    private void atTheCampfire() {
        var room = new Room(2);
        var party = Party.fresh(room, null, store, "game", SEED, () -> 1000);
        party.reached(CAMPFIRE);
        begin(party, room);
        cross(CAMPFIRE);
    }

    /**
     * The game closed and loaded again, the party back in the room it last reached.
     */
    private void reload() {
        matches.capture();
        party.save();
        var room = new Room(2);
        begin(Party.restore(room, store, store.load("game"), () -> 1000), room);
        cross(party.entry());
        matches.tick(Network.TICK);
    }

    private static Entity door(Match match, RoomId to) {
        return match.world().find(DoorComponent.class, TransformComponent.class,
            (e, door, at) -> to.equals(door.to)).orElseThrow();
    }

    /**
     * Every living hero walks up to the door to {@code to} and Ann holds it, until the party moved or 2 s passed.
     */
    private void hold(RoomId to) {
        var from = matches.match();
        var at = door(from, to).getComponent(TransformComponent.class).orElseThrow().pos;
        for (var player : party.players().values()) if (player.hero != null)
            player.hero.getComponent(TransformComponent.class).orElseThrow().pos.set(at);
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
        var input = new Protocol.Input();
        input.held = Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> SentProps.is(e, Props.DOOR) && Math.hypot(e.f - at.x, e.g - at.y) < 0.5).findFirst().orElseThrow().id;
        Asks.input(matches, ANN, input);
        for (int i = 0; i < 2 * Network.TICK_RATE && matches.match() == from; i++) {
            // The fight is not what is tested: nobody dies on the way out.
            matches.match().world().each(HealthComponent.class, h -> h.set(h.isDead() ? 0 : Math.max(h.current(), 1)));
            matches.tick(Network.TICK);
        }
    }

    private void cross(RoomId to) {
        hold(to);
        assertEquals(to, matches.match().room());
    }

    /**
     * The mobs that live in the party's room, by the marker each came from.
     */
    private Set<Placed> living() {
        var living = new HashSet<Placed>();
        matches.match().world().each(PlacedComponent.class, HealthComponent.class, (from, health) -> {
            if (!health.isDead()) living.add(from.as());
        });
        return living;
    }

    private void killMobs(int count) {
        var mobs = new ArrayList<Entity>();
        matches.match().world().eachEntity(PlacedComponent.class, HealthComponent.class, (e, m, h) -> mobs.add(e));
        for (var mob : mobs.subList(0, count)) mob.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        matches.tick(Network.TICK);
    }

    private Set<RoomId> saved() {
        var rooms = new HashSet<RoomId>();
        for (var room : party.toSave().rooms) rooms.add(SavedRoomId.toRoom(room.room));
        return rooms;
    }

    private boolean shut(RoomId to) {
        return door(matches.match(), to).getComponent(DoorComponent.class).orElseThrow().shut;
    }

    @Test
    void theWayFromTheCampfireIsOpenAndForgetsTheRoomBehind() {
        atTheCampfire();
        matches.tick(Network.TICK);
        assertFalse(shut(BOSS), "nothing guards the campfire room");
        assertTrue(matches.keeps(CAMPFIRE));
        cross(BOSS);
        assertFalse(matches.keeps(CAMPFIRE), "no match to go back to");
        assertEquals(Set.of(BOSS), saved(), "nor in the save");
        assertEquals(BOSS, party.entry());
        assertEquals(DEPTH, party.depth(), "still the same depth");
    }

    @Test
    void noDoorLeadsBackToTheCampfire() {
        atTheCampfire();
        cross(BOSS);
        killMobs(living().size());
        hold(CAMPFIRE);
        assertEquals(BOSS, matches.match().room(), "held, but it does not open");
        reload();
        assertEquals(BOSS, matches.match().room());
        hold(CAMPFIRE);
        assertEquals(BOSS, matches.match().room(), "nor in a reloaded game");
        assertEquals(Set.of(BOSS), saved());
    }

    @Test
    void whoRejoinsComesIntoTheBosssRoom() {
        atTheCampfire();
        cross(BOSS);
        party.leave(BOB);
        matches.leave(BOB);
        party.bind(BOB);
        matches.enter(BOB);
        assertTrue(matches.match().has(BOB));
        assertEquals(BOSS, matches.match().room());
    }

    @Test
    void theWayOnwardIsShutUntilTheBossIsDead() {
        atTheCampfire();
        cross(BOSS);
        matches.tick(Network.TICK);
        assertEquals(1, living().size(), "he waits alone");
        assertTrue(shut(NEXT));
        hold(NEXT);
        assertEquals(BOSS, matches.match().room());
        killMobs(1);
        matches.tick(Network.TICK);
        assertFalse(shut(NEXT));
        cross(NEXT);
        assertFalse(matches.keeps(BOSS));
        assertEquals(Set.of(NEXT), saved());
        assertEquals(DEPTH + 1, party.depth());
    }

    @Test
    void aReloadedGameIsBackInTheBosssRoomAndHeStaysDeadOnceHeIs() {
        atTheCampfire();
        cross(BOSS);
        var left = living();
        for (int i = 0; i < 2; i++) {
            reload();
            assertEquals(BOSS, matches.match().room());
            assertEquals(left, living(), "reload " + (i + 1));
            assertTrue(shut(NEXT));
        }
        killMobs(left.size());
        reload();
        assertTrue(living().isEmpty());
        assertFalse(shut(NEXT), "done stays done");
        cross(NEXT);
    }

    /**
     * Only the next depth gives a life back; the way to the boss does not.
     */
    @Test
    void theDeadComeBackAtTheNextDepthNotBeforeTheBoss() {
        atTheCampfire();
        var bob = party.players().get(BOB);
        bob.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        for (int i = 0; i < DEATH_TICKS; i++) matches.tick(Network.TICK);
        assertTrue(bob.dead());
        cross(BOSS);
        assertTrue(bob.dead(), "the campfire room does not revive");
        assertTrue(matches.match().has(BOB), "Bob watches");
        reload();
        bob = party.players().get(BOB);
        assertTrue(bob.dead());
        killMobs(living().size());
        matches.tick(Network.TICK);
        cross(NEXT);
        assertFalse(bob.dead());
        var health = bob.hero.getComponent(HealthComponent.class).orElseThrow();
        assertEquals(health.max() * 0.3, health.current(), 1e-6);
    }

    private Entity boss() {
        return matches.match().world().first(BossComponent.class).orElseThrow();
    }

    private double share() {
        return boss().getComponent(HealthComponent.class).orElseThrow().fraction();
    }

    private boolean has(EffectDef effect) {
        return boss().getComponent(EffectsComponent.class).orElseThrow().active().stream().anyMatch(a -> a.def == effect);
    }

    private void topple(int count) {
        var match = matches.match();
        for (var at : Pillars.standing(match.level()).subList(0, count))
            assertTrue(match.changer().change(match.world(), Pillars.fall(match.level(), at.x, at.y)));
        assertTrue(matches.tick(Network.TICK), "saved as it falls, his health with it");
    }

    private boolean chestShut() {
        return matches.match().world().first(ChestComponent.class).orElseThrow()
            .getComponent(ChestComponent.class).orElseThrow().shut;
    }

    /**
     * Whether the boss still keeps the Druid away.
     */
    private boolean druidAway() {
        var druid = matches.match().world().first(NpcComponent.class).orElseThrow()
            .getComponent(NpcComponent.class).orElseThrow();
        assertSame(Npcs.DRUID, druid.def);
        return druid.shut;
    }

    @Test
    void theDruidIsAwayAfterAReloadInTheFightAndThereAfterOneOnceTheBossIsDead() {
        atTheCampfire();
        cross(BOSS);
        assertTrue(druidAway());
        reload();
        assertTrue(druidAway());
        killMobs(1);
        matches.tick(Network.TICK);
        assertFalse(druidAway());
        reload();
        assertFalse(druidAway());
        assertEquals(1, npcsSeen());
    }

    /**
     * NPCs in what Ann is sent now.
     */
    private long npcsSeen() {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) matches.tick(Network.TICK);
        return Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> SentProps.is(e, Props.NPC)).count();
    }

    /**
     * Closing the game in the middle of the fight gives nothing back: neither pillars nor his health, and what he is
     * follows from the pillars.
     */
    @Test
    void aReloadInTheFightKeepsHisHealthAndThePillars() {
        atTheCampfire();
        cross(BOSS);
        var health = boss().getComponent(HealthComponent.class).orElseThrow();
        health.hurt(health.max() * 0.4);
        topple(3);
        for (int i = 0; i < 3; i++) {
            reload();
            assertEquals(0.6, share(), 1e-6, "reload " + (i + 1));
            assertEquals(1, Pillars.standing(matches.match().level()).size());
            assertTrue(has(Effects.ARMORED));
            assertFalse(has(Effects.ENRAGED));
            assertTrue(chestShut());
        }
        topple(1);
        reload();
        assertTrue(Pillars.standing(matches.match().level()).isEmpty());
        assertTrue(has(Effects.ENRAGED), "still angry");
        assertFalse(has(Effects.ARMORED));
        assertEquals(0.6, share(), 1e-6);
        killMobs(1);
        matches.tick(Network.TICK);
        assertFalse(chestShut());
        reload();
        assertFalse(chestShut(), "nor shut again");
        assertTrue(matches.match().world().first(BossComponent.class).isEmpty());
    }

    /**
     * Whom he called is not kept: they are gone, and he calls anew after his first wait.
     */
    @Test
    void whomHeCalledIsGoneAfterAReload() {
        atTheCampfire();
        cross(BOSS);
        var match = matches.match();
        for (var player : party.players().values())
            player.hero.getComponent(TransformComponent.class).orElseThrow().pos.set(12, 4, 1);
        for (int i = 0; i < 30 * Network.TICK_RATE && match.world().first(CalledComponent.class).isEmpty(); i++) {
            match.world().each(HealthComponent.class, h -> h.set(h.max()));
            matches.tick(Network.TICK);
        }
        assertTrue(match.world().first(CalledComponent.class).isPresent());
        reload();
        assertTrue(matches.match().world().first(CalledComponent.class).isEmpty());
        assertEquals(1, living().size());
        var call = boss().getComponent(ReinforcementsComponent.class).orElseThrow();
        assertEquals(call.call.first(), call.cooldown, 1);
    }

    @Test
    void theArenaHasOneChestAndTwoDoors() {
        atTheCampfire();
        cross(BOSS);
        var level = matches.match().level();
        assertEquals(1, level.props(Props.CHEST).size());
        assertEquals(List.of("entrance", "onward"), level.props(Props.DOOR).stream().map(PlacedProp::ref).sorted().toList());
    }
}
