package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.loot.LootPlace;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Rarity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.net.SentProps;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.save.MemorySaveStore;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Every item found in a room has the level of its depth, whichever way it is found, and keeps it wherever it goes.
 */
class ItemLevelInMatchTest {
    private static final int ANN = 1;
    private static final String[] ROOM = {"########", "#PCIO..#", "########"};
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

    private Match match(Party party, int depth) {
        var id = RoomId.spine(depth);
        var match = new Match(Place.room(id, Level.parse(ROOM), party.route(depth)), party.levelState(id), PartySize.SOLO,
            outbox, new SplittableRandom(1), party.record());
        match.enter(ANN, party.players().get(ANN));
        return match;
    }

    private static List<ItemInstance> floor(Match match) {
        var found = new ArrayList<ItemInstance>();
        match.world().eachEntity(ItemComponent.class, (e, item) -> found.add(item.item));
        return found;
    }

    private void click(Match match, Predicate<Protocol.EntityState> wanted) {
        outbox.clear();
        for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
        var interact = new Protocol.Interact();
        interact.id = Arrays.stream(outbox.to(ANN, Protocol.Snapshot.class).getLast().entities)
            .filter(wanted).findFirst().orElseThrow().id;
        match.handle(ANN, interact);
        match.tick(Network.TICK);
    }

    @Test
    void placedItemsChestsAndMobsGiveItemsOfTheDepthAlsoAfterAReload() {
        for (int depth : new int[]{1, 5, 12}) {
            var party = fresh();
            var match = match(party, depth);
            assertEquals(List.of(depth), floor(match).stream().map(ItemInstance::level).toList(), "the one placed");
            click(match, e -> SentProps.is(e, Props.CHEST));
            assertEquals(2, floor(match).size());

            // One orc in 12 or so drops something.
            party.players().get(ANN).hero.getComponent(AimComponent.class).orElseThrow().target.set(5, 1);
            var command = new Protocol.Command();
            command.line = "summon orc 20";
            for (int i = 0; i < 5; i++) match.handle(ANN, command);
            match.world().eachEntity(XpDropComponent.class,
                (e, xp) -> e.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE));
            match.tick(Network.TICK);
            var found = floor(match);
            assertTrue(found.size() > 3, "found " + found.size());
            for (var item : found) assertEquals(depth, item.level(), item.def().id());

            match.capture();
            assertEquals(Set.copyOf(found), Set.copyOf(floor(match(reloaded(party), depth))));
        }
    }

    @Test
    void anItemKeepsItsLevelThroughTheBagAndTheFloorAndTheSave() {
        var party = fresh();
        var match = match(party, 5);
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        click(match, e -> e.kind == NetKind.ITEM);
        var sheet = party.players().get(ANN).sheet;
        var item = sheet.inventory().get(0).orElseThrow();
        assertEquals(5, item.level());
        assertEquals(item, reloaded(party).players().get(ANN).sheet.inventory().get(0).orElseThrow());

        match.handle(ANN, Asks.drop(party.players().get(ANN), 0));
        match.tick(Network.TICK);
        assertTrue(sheet.inventory().isEmpty(0));
        assertEquals(List.of(item), floor(match));
    }

    @Test
    void aLevelThatIsNoRoomOfTheRunGivesItemsOfLevelOne() {
        var party = fresh();
        var place = new Place(null, Level.parse(ROOM), new LinkedHashMap<>());
        assertEquals(LootPlace.NO_ROOM, place.loot());
        assertEquals(LootPlace.NO_ROOM, place.chestLoot());
        var match = new Match(place, new LevelState(7), PartySize.SOLO, outbox, new SplittableRandom(1), party.record());
        assertEquals(List.of(1), floor(match).stream().map(ItemInstance::level).toList());
    }

    @Test
    void legendariesComeFromTheFirstBosssChestAndEverythingPastIt() {
        var party = fresh();
        int last = 1;
        while (!party.route(last).zone().last()) last++;
        for (int depth = 1; depth <= last + 1; depth++) {
            var room = Place.room(RoomId.spine(depth), Level.parse(ROOM), party.route(depth));
            assertEquals(depth > last, room.loot().allows(Rarity.LEGENDARY), "depth " + depth);
            assertEquals(room.loot(), room.chestLoot());
        }
        var boss = Place.room(RoomId.boss(last), Level.parse(ROOM), party.route(last));
        assertFalse(boss.loot().allows(Rarity.LEGENDARY), "its mobs and what lies there");
        assertTrue(boss.chestLoot().allows(Rarity.LEGENDARY));
        assertEquals(last, boss.chestLoot().level());
    }
}
