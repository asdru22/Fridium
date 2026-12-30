package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.combat.Cooldowns;
import io.github.asdru22.fridium.combat.Healing;
import io.github.asdru22.fridium.components.ability.CooldownsComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.level.PlacedComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Offers;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.GameSave.SavedRoomId;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import io.github.asdru22.fridium.server.save.VitalsData;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.systems.combat.DeathSystem;
import io.github.asdru22.fridium.systems.level.MobClearSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * What stays done on a level, and how hurt a hero stays, through doors, rejoining and the save.
 */
class PersistenceTest {
    private static final int ANN = 1, BOB = 2, ANN_AGAIN = 3;
    private static final RoomId CAVE = RoomId.spine(1);
    private static final Marker MOB = new Marker(MarkerKind.MOB, 2, 1, Level.PARSED_POOL);
    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB, ANN_AGAIN);
    private final MemorySaveStore store = new MemorySaveStore();

    private static Party seated(Party party, Room room, int... connections) {
        for (int c : connections) {
            assertTrue(room.join(c, c == BOB ? "bob-pc" : "ann-pc", c == BOB ? "Bob" : "Ann").isEmpty());
            if (room.hero(c) == null) room.pick(c, c == BOB ? HeroClass.ARCHER : HeroClass.PALADIN);
        }
        assertTrue(room.start(connections[0]));
        for (int c : connections) party.bind(c);
        return party;
    }

    private Party fresh(int... connections) {
        var room = new Room(2);
        return seated(Party.fresh(room, null, store, "game", 7, () -> 1000), room, connections);
    }

    /**
     * The saved game, read back with Ann in it.
     */
    private Party reloaded(Party party) {
        return reloaded(party, ANN);
    }

    /**
     * The saved game, read back with the players of {@code connections} in it.
     */
    private Party reloaded(Party party, int... connections) {
        party.save();
        var room = new Room(2);
        return seated(Party.restore(room, store, store.load("game"), () -> 1000), room, connections);
    }

    private Match match(Party party, String... rows) {
        return new Match(Place.room(CAVE, Level.parse(rows), party.route(CAVE.depth())), party.levelState(CAVE), PartySize.SOLO, outbox,
            new SplittableRandom(1), party.record());
    }

    private Match entered(Party party, int connection, String... rows) {
        var match = match(party, rows);
        match.enter(connection, party.players().get(connection));
        return match;
    }

    /**
     * The player of {@code connection}, the first in {@code match}, has the window of an enchanter beside its hero open:
     * its network id.
     */
    private static int enchanter(Match match, int connection) {
        var hero = match.world().firstWith(PlayerInputComponent.class, TransformComponent.class).orElseThrow().pos;
        var npc = Npc.spawn(match.world(), Npcs.ENCHANTER, hero.x, hero.y);
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        int id = npc.getComponent(NetIdComponent.class).orElseThrow().id();
        interact(match, connection, id);
        match.tick(Network.TICK);
        return id;
    }

    private static void buyOffer(Match match, int connection, int npc, int cell, int offer, int ticket) {
        var buy = new Protocol.BuyOffer();
        buy.npc = npc;
        buy.cell = cell;
        buy.offer = offer;
        buy.ticket = ticket;
        match.handle(connection, buy);
    }

    private Protocol.EntityState seen(Match match, int connection, Predicate<Protocol.EntityState> wanted) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        return Arrays.stream(outbox.to(connection, Protocol.Snapshot.class).getLast().entities)
            .filter(wanted).findFirst().orElse(null);
    }

    private static void interact(Match match, int connection, int id) {
        var interact = new Protocol.Interact();
        interact.id = id;
        match.handle(connection, interact);
        match.tick(Network.TICK);
    }

    @Test
    void aKilledMobStaysDeadAndALivingOneComesBackAlsoAfterTheSave() {
        String[] rows = {"######", "#PO.O#", "######"};
        var party = fresh(ANN);
        party.levelState(CAVE).use(MOB);
        for (var p : new Party[]{party, reloaded(party)}) {
            var match = entered(p, ANN, rows);
            assertNotNull(seen(match, ANN, e -> e.kind == NetKind.ACTOR), "the other mob lives");
            assertEquals(1, Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
                .filter(e -> e.kind == NetKind.ACTOR).count());
            match.leave(ANN);
        }
    }

    @Test
    void aBodyTakesOverTheVitalsItStartedFrom() {
        var party = fresh(ANN);
        var ann = party.players().get(ANN);
        ann.vitals = new VitalsData();
        ann.vitals.health = 50;
        entered(party, ANN, "#####", "#.P.#", "#####");
        assertNull(ann.vitals, "no stale copy beside the body");
        assertEquals(50, ann.vitalsNow().health);
    }

    @Test
    void aMobIsRememberedAsSoonAsItStartsDying() {
        var party = fresh(ANN);
        var world = new World()
            .addSystem(new DeathSystem())
            .addSystem(new MobClearSystem(party.levelState(CAVE)::use));
        var orc = EnemySpawner.spawn(world, Enemies.ORC, 2, 1)
            .addComponent(PlacedComponent.class,
                new PlacedComponent(MOB));
        world.update(Network.TICK);
        assertFalse(party.levelState(CAVE).used(MOB));
        orc.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        world.update(Network.TICK);
        assertTrue(party.levelState(CAVE).used(MOB));
    }

    @Test
    void aTakenItemStaysTaken() {
        String[] rows = {"#####", "#PI.#", "#####"};
        var party = fresh(ANN);
        var match = entered(party, ANN, rows);
        int item = seen(match, ANN, e -> e.kind == NetKind.ITEM).id;
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        interact(match, ANN, item);
        match.leave(ANN);
        assertNull(seen(entered(party, ANN, rows), ANN, e -> e.kind == NetKind.ITEM));
        assertNull(seen(entered(reloaded(party), ANN, rows), ANN, e -> e.kind == NetKind.ITEM));
    }

    @Test
    void aChestStaysOpenedForItsPlayerOnANewConnectionAndClosedForTheOthers() {
        var party = fresh(ANN, BOB);
        var match = match(party, "#####", "#PC.#", "#####");
        match.enter(ANN, party.players().get(ANN));
        match.enter(BOB, party.players().get(BOB));
        interact(match, ANN, seen(match, ANN, e -> SentProps.is(e, Props.CHEST)).id);
        assertNull(seen(match, ANN, e -> SentProps.is(e, Props.CHEST)));

        var ann = match.leave(ANN).orElseThrow();
        match.enter(ANN_AGAIN, ann);
        assertNull(seen(match, ANN_AGAIN, e -> SentProps.is(e, Props.CHEST)), "no second roll for rejoining");
        assertNotNull(seen(match, BOB, e -> SentProps.is(e, Props.CHEST)));
        assertNull(seen(entered(reloaded(party), ANN, "#####", "#PC.#", "#####"), ANN, e -> SentProps.is(e, Props.CHEST)));
    }

    /**
     * The mobs of {@code match}, by where they stand from left to right.
     */
    private static List<Entity> mobs(Match match) {
        var mobs = new ArrayList<Entity>();
        match.world().eachEntity(XpDropComponent.class, (e, xp) -> mobs.add(e));
        mobs.sort(Comparator.comparingDouble(e -> e.getComponent(TransformComponent.class).orElseThrow().pos.x));
        return mobs;
    }

    private long seenCount(Match match, int connection, NetKind kind) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        return Arrays.stream(outbox.to(connection, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == kind).count();
    }

    @Test
    void aRoomIsSavedWholeAndReloadedAsItWasLeft() {
        String[] rows = {"############", "#PC......OO#", "############"};
        var party = fresh(ANN, BOB);
        var match = match(party, rows);
        match.enter(ANN, party.players().get(ANN));
        match.enter(BOB, party.players().get(BOB));
        interact(match, ANN, seen(match, ANN, e -> SentProps.is(e, Props.CHEST)).id);
        var mobs = mobs(match);
        assertEquals(2, mobs.size());
        mobs.get(0).getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        // Whatever Ann's chest and the dead mob gave lies on the floor too: count only what is added below.
        long annItems = seenCount(match, ANN, NetKind.ITEM), annCoins = seenCount(match, ANN, NetKind.COIN);
        long bobItems = seenCount(match, BOB, NetKind.ITEM), bobCoins = seenCount(match, BOB, NetKind.COIN);
        var hurt = mobs.get(1);
        var health = hurt.getComponent(HealthComponent.class).orElseThrow();
        health.set(health.max() * 0.4);
        var at = hurt.getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(8.5f, 1.25f, at.z);
        var where = at.cpy();
        var bob = party.players().get(BOB).uid;
        Item.spawnFor(match.world(), ItemInstance.plain(PaladinWeapons.DULL_SWORD), 4, 1, Level.FLOOR_H, bob,
            match.ids());
        Item.spawn(match.world(), ItemInstance.plain(PaladinWeapons.DULL_SWORD), 5, 1, Level.FLOOR_H);
        Coin.spawn(match.world(), 7, 6, 1, Level.FLOOR_H);
        match.leave(ANN);
        match.leave(BOB);
        match.capture();

        // Bob and Ann come back on each other's connections: what is theirs follows their ids.
        var back = reloaded(party, BOB, ANN);
        var again = match(back, rows);
        var left = mobs(again);
        assertEquals(1, left.size(), "the killed mob stays gone");
        assertEquals(where, left.getFirst().getComponent(TransformComponent.class).orElseThrow().pos, "where it stood");
        var restored = left.getFirst().getComponent(HealthComponent.class).orElseThrow();
        assertEquals(0.4, restored.current() / restored.max(), 1e-9, "as hurt as it was");
        again.enter(ANN, back.players().get(ANN));
        again.enter(BOB, back.players().get(BOB));
        assertNull(seen(again, ANN, e -> SentProps.is(e, Props.CHEST)), "the chest stays opened for Ann");
        assertNotNull(seen(again, BOB, e -> SentProps.is(e, Props.CHEST)));
        assertEquals(annItems + 1, seenCount(again, ANN, NetKind.ITEM), "her loot and the public item");
        assertEquals(annCoins + 1, seenCount(again, ANN, NetKind.COIN));
        assertEquals(bobItems + 2, seenCount(again, BOB, NetKind.ITEM), "his own item and the public one");
        assertEquals(bobCoins + 1, seenCount(again, BOB, NetKind.COIN));
    }

    private static <T extends Component> T of(Party party, Class<T> type) {
        return party.players().get(ANN).hero.getComponent(type).orElseThrow();
    }

    @Test
    void aHeroComesBackAsHurtAsItLeft() {
        String[] rows = {"#####", "#.P.#", "#####"};
        var party = fresh(ANN);
        var match = entered(party, ANN, rows);
        of(party, HealthComponent.class).set(40);
        of(party, ManaComponent.class).set(15);
        of(party, CooldownsComponent.class).cooldowns.set(Cooldowns.artefact("orb"), 5, 9);
        double damage = of(party, StatsComponent.class).value(Stat.DAMAGE);
        of(party, EffectsComponent.class).resume(of(party, StatsComponent.class), Effects.STRENGTH, 3, 10, 1.2f);

        // Saved while playing, with the body still there.
        var back = reloaded(party);
        match.leave(ANN);
        entered(party, ANN, rows);
        entered(back, ANN, rows);
        for (var p : new Party[]{party, back}) {
            assertEquals(40, of(p, HealthComponent.class).current());
            assertEquals(15, of(p, ManaComponent.class).current());
            assertEquals(5, of(p, CooldownsComponent.class).cooldowns.left(Cooldowns.artefact("orb")));
            assertEquals(9, of(p, CooldownsComponent.class).cooldowns.total(Cooldowns.artefact("orb")));
            var effect = of(p, EffectsComponent.class).active().getFirst();
            assertSame(Effects.STRENGTH, effect.def);
            assertEquals(3, effect.remaining());
            assertEquals(10, effect.duration());
            assertEquals(1.2f, effect.power());
            assertEquals(damage * 1.3, of(p, StatsComponent.class).value(Stat.DAMAGE), 1e-5);
        }
    }

    /**
     * The weapon Ann wears in {@code party}.
     */
    private static ItemInstance weapon(Party party) {
        return party.players().get(ANN).sheet.inventory().equipped(EquipSlot.WEAPON).orElseThrow();
    }

    @Test
    void offersAreTheSameWhereverTheyAreAfterTheSave() {
        String[] rows = {"######", "#P...#", "######"};
        var party = fresh(ANN);
        party.reached(CAVE);
        var match = entered(party, ANN, rows);
        var inventory = party.players().get(ANN).sheet.inventory();
        var unseen = ItemInstance.plain(PaladinWeapons.SPEAR);
        var done = new ItemInstance(PaladinWeapons.SPEAR, 1, List.of(), Offers.of(List.of(), 5));
        var lying = ItemInstance.plain(PaladinWeapons.SPEAR).seen(9);
        enchanter(match, ANN);
        inventory.store(unseen);
        inventory.store(done);
        inventory.store(lying);
        Item.spawn(match.world(), lying, 3, 1);
        match.capture();

        var back = reloaded(party);
        var bag = back.players().get(ANN).sheet.inventory();
        assertEquals(weapon(party), weapon(back));
        assertNotNull(weapon(back).offers());
        assertNull(bag.get(0).orElseThrow().offers(), "an enchanter still has to see it");
        assertEquals(done, bag.get(1).orElseThrow(), "nothing left is not the same as not seen");
        assertEquals(lying, bag.get(2).orElseThrow());
        var floor = back.levelState(CAVE).contents().orElseThrow().loot();
        assertEquals(List.of(lying), floor.stream().map(RoomContents.Loot::item).toList());
    }

    /**
     * Going back to a save from before the visit, or from before a purchase, never gives other offers.
     */
    @Test
    void loadingAnOlderSaveRollsTheSameOffers() {
        String[] rows = {"#####", "#.P.#", "#####"};
        var party = fresh(ANN);
        party.reached(CAVE);
        var before = reloaded(party);
        var match = entered(party, ANN, rows);
        int npc = enchanter(match, ANN);
        enchanter(entered(before, ANN, rows), ANN);
        assertEquals(weapon(party), weapon(before));

        var older = reloaded(party);
        int cell = InventoryComponent.slotCell(EquipSlot.WEAPON), ticket = weapon(party).offers().ticket();
        for (var p : new Party[]{party, older}) p.players().get(ANN).sheet.setCoins(1000);
        buyOffer(match, ANN, npc, cell, 2, ticket);
        var resumed = entered(older, ANN, rows);
        buyOffer(resumed, ANN, enchanter(resumed, ANN), cell, 2, ticket);
        for (var p : new Party[]{party, older}) assertEquals(1, weapon(p).enchants().size());
        assertEquals(weapon(party), weapon(older));
    }

    /**
     * Once offers were rolled in a room, a reload goes on from there: another of the same item gets no known ones.
     */
    @Test
    void aRoomNeverRollsTheSameOffersTwice() {
        var party = fresh(ANN);
        party.reached(CAVE);
        var match = entered(party, ANN, "#####", "#.P.#", "#####");
        enchanter(match, ANN);
        var first = weapon(party);
        var back = reloaded(party);
        var inventory = back.players().get(ANN).sheet.inventory();
        inventory.store(ItemInstance.plain(first.def()));
        enchanter(entered(back, ANN, "#####", "#.P.#", "#####"), ANN);
        assertNotEquals(first.offers(), inventory.get(0).orElseThrow().offers());
    }

    @Test
    void aDeathOutsideTheLobbyIsWorthSavingOnce() {
        var party = fresh(ANN);
        var match = entered(party, ANN, "#####", "#.P.#", "#####");
        match.tick(Network.TICK);
        assertFalse(match.takeSaveDue());
        of(party, HealthComponent.class).hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        assertTrue(match.takeSaveDue());
        assertFalse(match.takeSaveDue());
        assertNull(party.toSave().heroes[0].vitals);
    }

    @Test
    void aChestRollsTheSameAfterTheSaveIsReloaded() {
        String[] rows = {"#####", "#PC.#", "#####"};
        var party = fresh(ANN);
        var back = reloaded(party);
        var first = chestLoot(entered(party, ANN, rows));
        assertEquals(first, chestLoot(entered(back, ANN, rows)));
    }

    @Test
    void openingAChestIsSavedAtOnce() {
        var match = entered(fresh(ANN), ANN, "#####", "#PC.#", "#####");
        match.tick(Network.TICK);
        assertFalse(match.takeSaveDue());
        chestLoot(match);
        assertTrue(match.takeSaveDue(), "so closing the game never opens it a second time");
        assertFalse(match.takeSaveDue());
    }

    /**
     * Opens the chest of {@code match} as Ann; the ids of what came out.
     */
    private List<String> chestLoot(Match match) {
        interact(match, ANN, seen(match, ANN, e -> SentProps.is(e, Props.CHEST)).id);
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        return Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
            .filter(e -> e.kind == NetKind.ITEM).map(e -> e.look).sorted().toList();
    }

    @Test
    void theLobbyHasNoDummyOnceTheRunBegan() {
        var party = fresh(ANN);
        assertFalse(party.levelState(MapFiles.LOBBY, LevelRules.LOBBY).used(MOB));
        party.reached(CAVE);
        assertTrue(party.levelState(MapFiles.LOBBY, LevelRules.LOBBY).used(MOB));
        assertTrue(reloaded(party).levelState(MapFiles.LOBBY, LevelRules.LOBBY).used(MOB), "nor in a reloaded game");
        assertEquals(1, party.toSave().rooms.length, "the cave alone");
    }

    @Test
    void aGameReloadedBeforeItsRunBeganStillHasTheDummy() {
        var back = reloaded(fresh(ANN, BOB), ANN, BOB);
        assertFalse(back.begun());
        assertFalse(back.levelState(MapFiles.LOBBY, LevelRules.of(MapFiles.LOBBY, back.begun())).used(MOB));
        back.reached(CAVE);
        assertTrue(reloaded(back, ANN, BOB).begun());
    }

    @Test
    void nothingHealsAHeroInTheLobby() {
        var healing = new Healing(new GameRecord());
        var hero = new World().spawn().addComponent(HealthComponent.class, new HealthComponent(100));
        hero.getComponent(HealthComponent.class).orElseThrow().set(40);
        hero.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        healing.heal(null, hero, 25);
        assertEquals(40, hero.getComponent(HealthComponent.class).orElseThrow().current());
    }

    @Test
    void theSeedIsSavedAndDecidesEachMarkersRolls() {
        var party = fresh(ANN);
        long roll = party.levelState(CAVE).rng(MOB, "mob").nextLong();
        assertEquals(roll, party.levelState(CAVE).rng(MOB, "mob").nextLong());
        assertEquals(roll, reloaded(party).levelState(CAVE).rng(MOB, "mob").nextLong(), "an untouched level too");
        party.levelState(CAVE).use(MOB);
        assertEquals(roll, reloaded(party).levelState(CAVE).rng(MOB, "mob").nextLong());
        assertNotEquals(roll, party.levelState(RoomId.spine(2)).rng(MOB, "mob").nextLong());
        assertNotEquals(roll, party.levelState(CAVE).rng(new PlacedProp(Props.CHEST, 1, 2), "mob").nextLong());
        assertNotEquals(roll, party.levelState(CAVE).rng(MOB, "loot").nextLong(), "each roll of a marker is its own");
    }

    @Test
    void everyRoomReachedIsSavedButNeverTheLobby() {
        var party = fresh(ANN);
        party.levelState(MapFiles.LOBBY, LevelRules.LOBBY).use(MOB);
        assertEquals(0, party.toSave().rooms.length);
        assertFalse(party.levelState(MapFiles.LOBBY, LevelRules.LOBBY).used(MOB));
        party.levelState(CAVE);
        var saved = party.toSave().rooms;
        assertEquals(1, saved.length, "untouched, it keeps its seed");
        assertEquals(CAVE, SavedRoomId.toRoom(saved[0].room));
    }
}
