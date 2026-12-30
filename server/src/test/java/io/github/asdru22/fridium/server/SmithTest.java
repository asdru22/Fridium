package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.progression.ItemGrowth;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Npc;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Offers;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Blacksmiths in a whole {@link Match} at depth 5, asked only through what clients send.
 */
@ExtendWith(TestItems.class)
class SmithTest {
    private static final int ANN = 1, BOB = 2, STRANGER = 9;
    private static final int DEPTH = 5, RICH = 10_000;
    /**
     * Coins from level 1 to 5, and from 3.
     */
    private static final int FROM_1 = 42 + 49 + 49 + 56, FROM_3 = 49 + 56;
    private static final int CHEST = InventoryComponent.slotCell(EquipSlot.CHESTPLATE),
        WEAPON = InventoryComponent.slotCell(EquipSlot.WEAPON);
    /**
     * Flat grass: the heroes appear on its left, a blacksmith and an enchanter stand a tile from them, another blacksmith
     * at the other end.
     */
    private static final Level LEVEL = level();

    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final IntMap<Player> players = new IntMap<>();
    private LevelState state = new LevelState(7);

    private static Level level() {
        var b = Level.builder(16, 4);
        for (int f = 0; f < 16; f++) for (int g = 0; g < 4; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.mark(new Marker(MarkerKind.HERO, 1, 1))
            .place(new PlacedProp(Props.NPC, 2, 1, Npcs.BLACKSMITH.id()))
            .place(new PlacedProp(Props.NPC, 1, 2, Npcs.ENCHANTER.id()))
            .place(new PlacedProp(Props.NPC, 14, 1, Npcs.BLACKSMITH.id())).build();
    }

    private Match match(Place place, int... connections) {
        var match = new Match(place, state, PartySize.SOLO, outbox, new SplittableRandom(1), new GameRecord());
        for (int c : connections) {
            var player = new Player("pc" + c, "p" + c, HeroSheet.of(HeroStart.basic(HeroClass.PALADIN)));
            player.sheet.setCoins(RICH);
            players.put(c, player);
            match.enter(c, player);
        }
        match.tick(Network.TICK);
        return match;
    }

    /**
     * A match in which every player of {@code connections}, rich and with {@code bag} in its first cells, has the near
     * blacksmith's window open, and nothing sent yet.
     */
    private Match smithing(List<ItemInstance> bag, int... connections) {
        var match = match(new Place(RoomId.spine(DEPTH), LEVEL, Map.of(), null, LevelRules.RUN), connections);
        for (int c : connections) {
            for (var item : bag) players.get(c).sheet.give(item, 1);
            open(match, c, npc(match, Npcs.BLACKSMITH, 0));
        }
        outbox.clear();
        match.takeSaveDue();
        return match;
    }

    private static ItemInstance item(ItemDef def, int level) {
        return ItemInstance.plain(def, level);
    }

    private static int npc(Match match, NpcDef def, int index) {
        var ids = new ArrayList<Integer>();
        match.world().eachEntity(NpcComponent.class, (e, who) -> {
            if (who.def == def) ids.add(e.getComponent(NetIdComponent.class).orElseThrow().id());
        });
        return ids.get(index);
    }

    private void open(Match match, int connection, int npc) {
        var interact = new Protocol.Interact();
        interact.id = npc;
        match.handle(connection, interact);
        match.tick(Network.TICK);
        assertTrue(hero(connection).hasComponent(VisitComponent.class), "window of " + connection);
    }

    private Entity hero(int connection) {
        return players.get(connection).hero;
    }

    private void place(int connection, float f, float g) {
        var at = hero(connection).getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(f, g, at.z);
    }

    private static void raise(Match match, int connection, int npc, int cell, int to, int seen) {
        var raise = new Protocol.RaiseItem();
        raise.npc = npc;
        raise.cell = cell;
        raise.to = to;
        raise.seen = seen;
        match.handle(connection, raise);
    }

    /**
     * At the near blacksmith, for an item that is still as {@code seen}.
     */
    private static void raise(Match match, int connection, int cell, ItemInstance seen) {
        raise(match, connection, npc(match, Npcs.BLACKSMITH, 0), cell, DEPTH, seen.stamp());
    }

    private ItemInstance at(int connection, int cell) {
        return players.get(connection).sheet.inventory().get(cell).orElseThrow();
    }

    private int coins(int connection) {
        return players.get(connection).sheet.progress().coins();
    }

    private static void move(Match match, int connection, int from, int to) {
        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = to;
        match.handle(connection, move);
    }

    private double stat(int connection, Stat stat) {
        return hero(connection).getComponent(StatsComponent.class).orElseThrow().value(stat);
    }

    private HealthComponent health(int connection) {
        return hero(connection).getComponent(HealthComponent.class).orElseThrow();
    }

    /**
     * That the player has the items {@code bag} in its first cells and its starting weapon as they were, all its coins, was
     * told nothing, and that there is nothing to save.
     */
    private void assertNothingRaised(Match match, int connection, ItemInstance... bag) {
        for (int i = 0; i < bag.length; i++) assertEquals(bag[i], at(connection, i));
        assertEquals(1, at(connection, WEAPON).level());
        assertEquals(RICH, coins(connection));
        assertTrue(outbox.to(connection, Protocol.Denied.class).isEmpty());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void theClientHearsTheDepthBeforeTheWindowOpensAndNoItemIsTouched() {
        var match = match(new Place(RoomId.spine(DEPTH), LEVEL, Map.of(), null, LevelRules.RUN), ANN, BOB);
        outbox.clear();
        match.takeSaveDue();
        open(match, ANN, npc(match, Npcs.BLACKSMITH, 0));
        var kinds = outbox.kindsTo(ANN);
        assertTrue(kinds.indexOf(Protocol.SmithState.class) >= 0
            && kinds.indexOf(Protocol.SmithState.class) < kinds.indexOf(Protocol.NpcVisit.class));
        assertEquals(DEPTH, outbox.to(ANN, Protocol.SmithState.class).getFirst().depth);
        assertEquals(Npcs.BLACKSMITH.id(), outbox.to(ANN, Protocol.NpcVisit.class).getFirst().kind);
        assertTrue(outbox.to(BOB, Protocol.SmithState.class).isEmpty());
        assertNull(at(ANN, WEAPON).offers(), "only an enchanter makes offers");
        assertFalse(match.takeSaveDue());
    }

    @Test
    void anItemInTheBagIsRaisedToTheDepthPaidAndSavedTogether() {
        var sword = item(TestItems.SPEAR, 3);
        var match = smithing(List.of(sword), ANN);
        raise(match, ANN, 0, sword);
        assertEquals(item(TestItems.SPEAR, DEPTH), at(ANN, 0));
        assertEquals(RICH - FROM_3, coins(ANN));
        assertEquals(List.of(Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ANN));
        assertEquals(DEPTH, outbox.to(ANN, Protocol.InventoryState.class).getFirst().cells[0].level);
        assertTrue(match.takeSaveDue());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void whatIsRaisedKeepsItsEnchantmentsAndItsOffers() {
        var sword = item(TestItems.SWORD, 2).withEnchant(new Enchant(Enchantments.LEECH, 2)).seen(11);
        var match = smithing(List.of(sword), ANN);
        raise(match, ANN, 0, sword);
        assertEquals(DEPTH, at(ANN, 0).level());
        assertEquals(sword.enchants(), at(ANN, 0).enchants());
        assertEquals(sword.offers(), at(ANN, 0).offers(), "what comes after a purchase too");
    }

    /**
     * As a game loaded from before the visit to the enchanter, with a trip to the blacksmith instead of the one before.
     */
    @Test
    void raisingItemsFirstNeverMakesAnEnchanterOfferSomethingElse() {
        for (var bag : List.of(List.of(item(TestItems.SWORD, 2)),
            List.of(item(TestItems.SWORD, 3), item(TestItems.HELMET, 1), item(TestItems.SWORD, 2)))) {
            state = new LevelState(7);
            var match = smithing(bag, ANN);
            open(match, ANN, npc(match, Npcs.ENCHANTER, 0));
            var offered = offers(bag.size());

            state = new LevelState(7);
            match = smithing(bag, ANN);
            for (int i = 0; i < bag.size(); i++) raise(match, ANN, i, bag.get(i));
            assertEquals(DEPTH, at(ANN, 0).level());
            open(match, ANN, npc(match, Npcs.ENCHANTER, 0));
            assertEquals(offered, offers(bag.size()));
        }
    }

    private Set<Offers> offers(int items) {
        return IntStream.range(0, items).mapToObj(i -> at(ANN, i).offers()).collect(Collectors.toSet());
    }

    @Test
    void anItemOfTheDepthOrDeeperIsRefused() {
        var even = item(TestItems.SPEAR, DEPTH);
        var deeper = item(TestItems.SWORD, DEPTH + 2);
        var match = smithing(List.of(even, deeper), ANN);
        raise(match, ANN, 0, even);
        raise(match, ANN, 1, deeper);
        assertNothingRaised(match, ANN, even, deeper);
    }

    /**
     * So there is nothing to gain from buying an item to have it raised in the same room.
     */
    @Test
    void whatAMerchantOfTheDepthSellsIsAlreadyOfIt() {
        var place = new Place(RoomId.spine(DEPTH), LEVEL, Map.of(), null, LevelRules.RUN);
        var stock = Stock.roll(Items.all(), place.loot(), EnumSet.of(HeroClass.PALADIN), 1, new SplittableRandom(1));
        var bought = stock.item(0);
        var match = smithing(List.of(bought), ANN);
        raise(match, ANN, 0, bought);
        assertNothingRaised(match, ANN, bought);
    }

    @Test
    void aDoubleClickPaysOnce() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN);
        raise(match, ANN, 0, sword);
        outbox.clear();
        match.takeSaveDue();
        raise(match, ANN, 0, sword);
        assertEquals(RICH - FROM_1, coins(ANN));
        assertEquals(DEPTH, at(ANN, 0).level());
        assertTrue(outbox.to(ANN).isEmpty());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void aClickOnWhatIsNoLongerThereRaisesNothingElse() {
        var sword = item(TestItems.SWORD, 1);
        var enchanted = sword.withEnchant(new Enchant(Enchantments.LEECH, 1));
        var others = List.of(item(TestItems.SPEAR, 1), item(TestItems.SWORD, 2), enchanted, sword.seen(3));
        for (var other : others) {
            var match = smithing(List.of(sword, other), ANN);
            move(match, ANN, 0, 1);
            match.takeSaveDue();
            raise(match, ANN, 0, sword);
            raise(match, ANN, 7, sword);
            assertNothingRaised(match, ANN, other, sword);
            raise(match, ANN, 1, sword);
            assertEquals(DEPTH, at(ANN, 1).level(), "still to be had where it is");
            assertEquals(other, at(ANN, 0));
        }

        var match = smithing(List.of(sword, item(TestItems.SPEAR, 1)), ANN);
        match.handle(ANN, Asks.sell(players.get(ANN), 0));
        int left = coins(ANN);
        raise(match, ANN, 0, sword);
        assertEquals(left, coins(ANN));

        match = smithing(List.of(sword, item(TestItems.SPEAR, 1)), ANN);
        match.handle(ANN, Asks.drop(players.get(ANN), 0));
        raise(match, ANN, 0, sword);
        assertEquals(RICH, coins(ANN));
        assertTrue(players.get(ANN).sheet.inventory().isEmpty(0));
        assertEquals(1, at(ANN, 1).level());
    }

    @Test
    void nonsenseFromAClientDoesNothing() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN);
        int smith = npc(match, Npcs.BLACKSMITH, 0);
        for (int cell : new int[]{-1, 1, WEAPON, InventoryComponent.CELLS, Integer.MAX_VALUE, Integer.MIN_VALUE})
            raise(match, ANN, cell, sword);
        for (int to : new int[]{0, 1, DEPTH - 1, DEPTH + 1, Integer.MAX_VALUE, Integer.MIN_VALUE})
            raise(match, ANN, smith, 0, to, sword.stamp());
        for (int id : new int[]{-1, smith + 100, npc(match, Npcs.ENCHANTER, 0), npc(match, Npcs.BLACKSMITH, 1)})
            raise(match, ANN, id, 0, DEPTH, sword.stamp());
        for (int seen : new int[]{0, sword.stamp() + 1, item(TestItems.SPEAR, 1).stamp()})
            raise(match, ANN, smith, 0, DEPTH, seen);
        raise(match, STRANGER, smith, 0, DEPTH, sword.stamp());
        assertNothingRaised(match, ANN, sword);
    }

    @Test
    void withoutThatBlacksmithsWindowOpenNothingIsRaised() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN);
        int smith = npc(match, Npcs.BLACKSMITH, 0);
        place(ANN, 6, 1);
        raise(match, ANN, 0, sword);
        assertNothingRaised(match, ANN, sword);
        match.tick(Network.TICK);
        place(ANN, 1, 1);
        raise(match, ANN, 0, sword);
        assertNothingRaised(match, ANN, sword);

        open(match, ANN, smith);
        match.handle(ANN, new Protocol.LeaveNpc());
        raise(match, ANN, 0, sword);
        assertNothingRaised(match, ANN, sword);

        int enchanter = npc(match, Npcs.ENCHANTER, 0);
        open(match, ANN, enchanter);
        var seen = at(ANN, 0);
        raise(match, ANN, 0, seen);
        raise(match, ANN, enchanter, 0, DEPTH, seen.stamp());
        assertEquals(1, at(ANN, 0).level());
        assertEquals(RICH, coins(ANN));
    }

    @Test
    void whatOneCannotPayIsRefusedWithAWordAndExactlyEnoughIsNot() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN);
        players.get(ANN).sheet.setCoins(FROM_1 - 1);
        raise(match, ANN, 0, sword);
        assertEquals(sword, at(ANN, 0));
        assertEquals(FROM_1 - 1, coins(ANN));
        assertEquals(List.of(Protocol.Denied.class), outbox.kindsTo(ANN));
        assertEquals(Txt.TRADE_TOO_POOR, outbox.to(ANN, Protocol.Denied.class).getFirst().reason);
        assertFalse(match.takeSaveDue());
        players.get(ANN).sheet.setCoins(FROM_1);
        raise(match, ANN, 0, sword);
        assertEquals(0, coins(ANN));
        assertEquals(DEPTH, at(ANN, 0).level());
    }

    @Test
    void thePriceIsTheSameForEveryRarity() {
        var bag = List.of(item(TestItems.SWORD, 3), item(TestItems.SPEAR, 3), item(TestItems.CHESTPLATE, 3),
            item(TestItems.AMULET, 3));
        assertEquals(4, bag.stream().map(i -> i.def().rarity()).distinct().count());
        var match = smithing(bag, ANN);
        for (int i = 0; i < bag.size(); i++) {
            raise(match, ANN, i, bag.get(i));
            assertEquals(RICH - (i + 1) * FROM_3, coins(ANN));
        }
    }

    @Test
    void raisingWhatIsWornCountsAtOnceButHealsNothing() {
        var worn = item(TestItems.CHESTPLATE, 1).withEnchant(new Enchant(Enchantments.THORNS, 1));
        var match = smithing(List.of(worn), ANN);
        double base = stat(ANN, Stat.MAX_HEALTH), damage = stat(ANN, Stat.DAMAGE);
        move(match, ANN, 0, CHEST);
        assertEquals(base + 25, health(ANN).max(), 1e-6);
        health(ANN).set(40);
        raise(match, ANN, CHEST, worn);
        assertEquals(DEPTH, at(ANN, CHEST).level());
        assertEquals(base + 25 * ItemGrowth.health(DEPTH), health(ANN).max(), 1e-6);
        assertEquals(40, health(ANN).current(), 1e-6);
        assertEquals(at(ANN, CHEST).enchants().getFirst().def().perks(1, DEPTH),
            hero(ANN).getComponent(PerksComponent.class).orElseThrow().all(), "its enchantment too");

        // Taking it off and on gives no more.
        double max = health(ANN).max();
        move(match, ANN, CHEST, 0);
        move(match, ANN, 0, CHEST);
        assertEquals(max, health(ANN).max(), 1e-6);
        assertEquals(40, health(ANN).current(), 1e-6);

        var weapon = at(ANN, WEAPON);
        double own = weapon.stats().modifiers().stream().filter(m -> m.stat() == Stat.DAMAGE).findFirst().orElseThrow().value();
        raise(match, ANN, WEAPON, weapon);
        assertEquals(damage + own * (ItemGrowth.damage(DEPTH) - 1), stat(ANN, Stat.DAMAGE), 1e-6);
    }

    @Test
    void aDyingHeroRaisesNothing() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN, BOB);
        health(ANN).hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        raise(match, ANN, 0, sword);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        raise(match, ANN, 0, sword);
        assertEquals(RICH, coins(ANN));
        assertEquals(sword, at(ANN, 0));
    }

    @Test
    void twoPlayersAtOneBlacksmithEachRaiseTheirOwn() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN, BOB);
        raise(match, BOB, 0, sword);
        assertEquals(sword, at(ANN, 0));
        assertEquals(RICH, coins(ANN));
        assertTrue(outbox.to(ANN).isEmpty());
        assertEquals(DEPTH, at(BOB, 0).level());
        assertEquals(RICH - FROM_1, coins(BOB));
    }

    /**
     * An item sells for what its rarity says, whatever its level, so raising one only ever costs.
     */
    @Test
    void aRaisedItemSellsForNoMore() {
        var sword = item(TestItems.SWORD, 1);
        var match = smithing(List.of(sword), ANN);
        raise(match, ANN, 0, sword);
        match.handle(ANN, Asks.sell(players.get(ANN), 0));
        assertEquals(RICH - FROM_1 + 5, coins(ANN));
    }

    /**
     * Only a command brings a blacksmith to the lobby; a playtested map may have one of its own.
     */
    @Test
    void whereThereIsNoDepthNothingIsRaised() {
        for (var rules : List.of(LevelRules.NEW_LOBBY, LevelRules.LOBBY, LevelRules.RUN)) {
            var match = match(Place.start(LEVEL, RoomId.spine(1), rules), ANN);
            var sword = item(TestItems.SWORD, 1);
            players.get(ANN).sheet.give(sword, 1);
            var at = hero(ANN).getComponent(TransformComponent.class).orElseThrow().pos;
            var smith = Npc.spawn(match.world(), Npcs.BLACKSMITH, at.x, at.y);
            for (int i = 0; i < Network.SNAPSHOT_EVERY; i++) match.tick(Network.TICK);
            int id = smith.getComponent(NetIdComponent.class).orElseThrow().id();
            outbox.clear();
            open(match, ANN, id);
            assertEquals(0, outbox.to(ANN, Protocol.SmithState.class).getFirst().depth);
            match.takeSaveDue();
            for (int to : new int[]{0, 1, 2}) raise(match, ANN, id, 0, to, sword.stamp());
            assertNothingRaised(match, ANN, sword);
        }
    }
}
