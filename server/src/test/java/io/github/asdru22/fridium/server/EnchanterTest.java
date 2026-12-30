package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.inventory.ItemComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Armor;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.NpcDef;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.entities.Item;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Enchanters in a whole {@link Match}, asked only through what clients send.
 */
class EnchanterTest {
    private static final int ANN = 1, BOB = 2, STRANGER = 9;
    private static final RoomId ROOM = RoomId.spine(3);
    private static final int RICH = 1_000_000;
    private static final int WEAPON = InventoryComponent.slotCell(EquipSlot.WEAPON);
    /**
     * Flat grass: the heroes appear on its left, an enchanter and a merchant stand a tile from them, another enchanter
     * at the other end.
     */
    private static final Level LEVEL = level();

    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB);
    private final IntMap<Player> players = new IntMap<>();
    private final LevelState state = new LevelState(7);

    private static Level level() {
        var b = Level.builder(16, 4);
        for (int f = 0; f < 16; f++) for (int g = 0; g < 4; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        return b.mark(new Marker(MarkerKind.HERO, 1, 1))
            .place(new PlacedProp(Props.NPC, 2, 1, Npcs.ENCHANTER.id()))
            .place(new PlacedProp(Props.NPC, 1, 2, Npcs.MERCHANT.id()))
            .place(new PlacedProp(Props.NPC, 14, 1, Npcs.ENCHANTER.id())).build();
    }

    /**
     * A match with the players of {@code connections} in it, all rich and each with a plain chestplate in its first
     * cell, after its first tick.
     */
    private Match with(int... connections) {
        var match = new Match(new Place(ROOM, LEVEL, Map.of(), null, LevelRules.RUN), state, PartySize.SOLO, outbox,
            new SplittableRandom(1), new GameRecord());
        for (int c : connections) {
            var player = new Player("pc" + c, "p" + c, HeroSheet.of(HeroStart.basic(HeroClass.values()[c - 1])));
            player.sheet.setCoins(RICH);
            player.sheet.give(ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE), 1);
            players.put(c, player);
            match.enter(c, player);
        }
        match.tick(Network.TICK);
        return match;
    }

    /**
     * A match in which every player of {@code connections} has the near enchanter's window open, and nothing sent yet.
     */
    private Match enchanting(int... connections) {
        var match = with(connections);
        for (int c : connections) open(match, c, npc(match, Npcs.ENCHANTER, 0));
        outbox.clear();
        match.takeSaveDue();
        return match;
    }

    /**
     * The network id of NPC number {@code index} among those that are {@code def}.
     */
    private static int npc(Match match, NpcDef def, int index) {
        var ids = new ArrayList<Integer>();
        match.world().eachEntity(NpcComponent.class, (e, who) -> {
            if (who.def == def) ids.add(e.getComponent(NetIdComponent.class).orElseThrow().id());
        });
        return ids.get(index);
    }

    private void open(Match match, int connection, int npc) {
        click(match, connection, npc);
        match.tick(Network.TICK);
        assertTrue(visits(connection), "window of " + connection);
    }

    private static void click(Match match, int connection, int id) {
        var interact = new Protocol.Interact();
        interact.id = id;
        match.handle(connection, interact);
    }

    private boolean visits(int connection) {
        return hero(connection).hasComponent(VisitComponent.class);
    }

    private Entity hero(int connection) {
        return players.get(connection).hero;
    }

    private void place(int connection, float f, float g) {
        var at = hero(connection).getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(f, g, at.z);
    }

    private static void buy(Match match, int connection, int npc, int cell, int offer, int ticket) {
        var buy = new Protocol.BuyOffer();
        buy.npc = npc;
        buy.cell = cell;
        buy.offer = offer;
        buy.ticket = ticket;
        match.handle(connection, buy);
    }

    /**
     * At the near enchanter.
     */
    private static void buy(Match match, int connection, int cell, int offer, int ticket) {
        buy(match, connection, npc(match, Npcs.ENCHANTER, 0), cell, offer, ticket);
    }

    private InventoryComponent inventory(int connection) {
        return players.get(connection).sheet.inventory();
    }

    private ItemInstance item(int connection, int cell) {
        return inventory(connection).get(cell).orElseThrow();
    }

    private int ticket(int connection, int cell) {
        return item(connection, cell).offers().ticket();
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

    /**
     * That no item of the player is enchanted, no coin gone, nothing said and nothing to save.
     */
    private void assertNothingBought(Match match, int connection) {
        assertEquals(RICH, coins(connection));
        for (int i = 0; i < InventoryComponent.CELLS; i++)
            inventory(connection).get(i).ifPresent(item -> assertEquals(List.of(), item.enchants()));
        assertTrue(outbox.to(connection, Protocol.Denied.class).isEmpty());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void openingGivesEveryItemOffersOnceBeforeTheWindowOpensAndOnlyItsOwnerHearsOfThem() {
        var match = with(ANN, BOB);
        outbox.clear();
        match.takeSaveDue();
        open(match, ANN, npc(match, Npcs.ENCHANTER, 0));
        assertTrue(match.takeSaveDue(), "so closing the game never rolls them again");
        var kinds = outbox.kindsTo(ANN);
        assertTrue(kinds.indexOf(Protocol.InventoryState.class) >= 0
            && kinds.indexOf(Protocol.InventoryState.class) < kinds.indexOf(Protocol.NpcVisit.class));
        assertEquals(Npcs.ENCHANTER.id(), outbox.to(ANN, Protocol.NpcVisit.class).getFirst().kind);
        var sent = outbox.to(ANN, Protocol.InventoryState.class).getFirst().cells;
        for (int cell : new int[]{0, WEAPON}) {
            assertEquals(3, sent[cell].offers.length, "worn or in the bag");
            assertEquals(ticket(ANN, cell), sent[cell].ticket);
        }
        assertTrue(outbox.to(BOB, Protocol.InventoryState.class).isEmpty());
        assertNull(item(BOB, 0).offers());

        var before = item(ANN, 0);
        match.handle(ANN, new Protocol.LeaveNpc());
        outbox.clear();
        open(match, ANN, npc(match, Npcs.ENCHANTER, 0));
        assertSame(before, item(ANN, 0));
        assertTrue(outbox.to(ANN, Protocol.InventoryState.class).isEmpty(), "nothing new to tell");
        assertFalse(match.takeSaveDue());
    }

    @Test
    void anotherEnchanterShowsTheSameOffers() {
        var match = enchanting(ANN);
        var before = item(ANN, 0);
        place(ANN, 13, 1);
        match.tick(Network.TICK);
        assertFalse(visits(ANN), "too far from the first");
        int other = npc(match, Npcs.ENCHANTER, 1);
        open(match, ANN, other);
        assertSame(before, item(ANN, 0));
        buy(match, ANN, 0, 0, before.offers().ticket());
        assertNothingBought(match, ANN);
        buy(match, ANN, other, 0, 0, before.offers().ticket());
        assertEquals(List.of(before.offers().list().getFirst()), item(ANN, 0).enchants());
    }

    @Test
    void comingBackToTheRoomShowsTheSameOffers() {
        var match = enchanting(ANN);
        var before = item(ANN, 0);
        match.arrive(ANN, match.leave(ANN).orElseThrow(), null);
        match.tick(Network.TICK);
        assertFalse(visits(ANN), "the window closed with the room");
        buy(match, ANN, 0, 0, before.offers().ticket());
        assertNothingBought(match, ANN);
        open(match, ANN, npc(match, Npcs.ENCHANTER, 0));
        assertSame(before, item(ANN, 0));
    }

    @Test
    void aBoughtOfferIsPaidOnTheItemAndSavedTogether() {
        var match = enchanting(ANN);
        var offers = item(ANN, 0).offers();
        var offer = offers.list().get(1);
        buy(match, ANN, 0, 1, offers.ticket());
        assertEquals(List.of(offer), item(ANN, 0).enchants());
        assertEquals(RICH - offer.price(), coins(ANN));
        assertEquals(List.of(Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ANN));
        assertNotEquals(offers.ticket(), ticket(ANN, 0));
        assertTrue(match.takeSaveDue());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void aDoubleClickPaysOnce() {
        var match = enchanting(ANN);
        int ticket = ticket(ANN, 0);
        buy(match, ANN, 0, 0, ticket);
        var bought = item(ANN, 0);
        int left = coins(ANN);
        outbox.clear();
        match.takeSaveDue();
        for (int offer = 0; offer < 3; offer++) buy(match, ANN, 0, offer, ticket);
        assertSame(bought, item(ANN, 0));
        assertEquals(left, coins(ANN));
        assertTrue(outbox.to(ANN).isEmpty());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void anItemSoldMovedOrDroppedBeforeTheClickArrivesIsNotEnchantedNorIsWhatTookItsPlace() {
        var match = enchanting(ANN);
        int ticket = ticket(ANN, 0);
        move(match, ANN, 0, 7);
        buy(match, ANN, 0, 0, ticket);
        players.get(ANN).sheet.give(ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE), 1);
        buy(match, ANN, 0, 0, ticket);
        assertNothingBought(match, ANN);
        buy(match, ANN, 7, 0, ticket);
        assertEquals(1, item(ANN, 7).enchants().size(), "still to be had where it is");

        match = enchanting(ANN);
        ticket = ticket(ANN, 0);
        match.handle(ANN, Asks.sell(players.get(ANN), 0));
        int left = coins(ANN);
        buy(match, ANN, 0, 0, ticket);
        assertEquals(left, coins(ANN));

        match = enchanting(ANN);
        ticket = ticket(ANN, 0);
        match.handle(ANN, Asks.drop(players.get(ANN), 0));
        buy(match, ANN, 0, 0, ticket);
        assertNothingBought(match, ANN);
    }

    @Test
    void nonsenseFromAClientDoesNothing() {
        var match = enchanting(ANN);
        int ticket = ticket(ANN, 0), npc = npc(match, Npcs.ENCHANTER, 0);
        for (int cell : new int[]{-1, 1, WEAPON, InventoryComponent.CELLS, Integer.MAX_VALUE, Integer.MIN_VALUE})
            buy(match, ANN, cell, 0, ticket);
        for (int offer : new int[]{-1, 3, Integer.MAX_VALUE, Integer.MIN_VALUE}) buy(match, ANN, 0, offer, ticket);
        for (int id : new int[]{-1, npc + 1, npc(match, Npcs.MERCHANT, 0), npc(match, Npcs.ENCHANTER, 1)})
            buy(match, ANN, id, 0, 0, ticket);
        buy(match, ANN, 0, 0, ticket + 1);
        buy(match, STRANGER, 0, 0, ticket);
        assertNothingBought(match, ANN);
    }

    @Test
    void withoutAnEnchantersWindowOpenNothingIsSold() {
        var match = enchanting(ANN);
        int ticket = ticket(ANN, 0), npc = npc(match, Npcs.ENCHANTER, 0);
        match.handle(ANN, new Protocol.LeaveNpc());
        buy(match, ANN, 0, 0, ticket);
        assertNothingBought(match, ANN);

        int merchant = npc(match, Npcs.MERCHANT, 0);
        open(match, ANN, merchant);
        match.takeSaveDue();
        buy(match, ANN, merchant, 0, 0, ticket);
        buy(match, ANN, npc, 0, 0, ticket);
        assertNothingBought(match, ANN);

        open(match, ANN, npc);
        place(ANN, 6, 1);
        buy(match, ANN, 0, 0, ticket);
        match.tick(Network.TICK);
        assertFalse(visits(ANN));
        buy(match, ANN, 0, 0, ticket);
        assertNothingBought(match, ANN);
    }

    @Test
    void anOfferOneCannotPayIsRefusedWithAWordAndExactlyEnoughIsNot() {
        var match = enchanting(ANN);
        var before = item(ANN, 0);
        int price = before.offers().list().getFirst().price();
        players.get(ANN).sheet.setCoins(price - 1);
        buy(match, ANN, 0, 0, before.offers().ticket());
        assertSame(before, item(ANN, 0));
        assertEquals(price - 1, coins(ANN));
        assertEquals(List.of(Protocol.Denied.class), outbox.kindsTo(ANN));
        assertEquals(Txt.TRADE_TOO_POOR, outbox.to(ANN, Protocol.Denied.class).getFirst().reason);
        assertFalse(match.takeSaveDue());
        players.get(ANN).sheet.setCoins(price);
        buy(match, ANN, 0, 0, before.offers().ticket());
        assertEquals(0, coins(ANN));
        assertEquals(1, item(ANN, 0).enchants().size());
    }

    @Test
    void twoPlayersAtOneEnchanterEachBuyForTheirOwnItem() {
        var match = enchanting(ANN, BOB);
        assertNotEquals(item(ANN, 0).offers(), item(BOB, 0).offers(), "the same chestplate, other offers");
        var ann = item(ANN, 0);
        var bob = item(BOB, 0).offers();
        buy(match, ANN, 0, 0, bob.ticket());
        assertSame(ann, item(ANN, 0), "nobody buys another's offer");
        buy(match, BOB, 0, 2, bob.ticket());
        assertSame(ann, item(ANN, 0));
        assertEquals(RICH, coins(ANN));
        assertTrue(outbox.to(ANN).isEmpty());
        assertEquals(List.of(bob.list().get(2)), item(BOB, 0).enchants());
        buy(match, ANN, 0, 0, ann.offers().ticket());
        assertEquals(1, item(ANN, 0).enchants().size());
    }

    @Test
    void enchantingWhatIsWornCountsAtOnce() {
        var match = enchanting(ANN);
        assertTrue(hero(ANN).getComponent(PerksComponent.class).orElseThrow().all().isEmpty());
        buy(match, ANN, WEAPON, 0, ticket(ANN, WEAPON));
        assertEquals(1, hero(ANN).getComponent(PerksComponent.class).orElseThrow().all().size());
    }

    @Test
    void aDyingHeroBuysNothingAndItsWindowCloses() {
        var match = enchanting(ANN, BOB);
        int ticket = ticket(ANN, 0);
        hero(ANN).getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        assertEquals(Protocol.NpcVisit.NONE, outbox.to(ANN, Protocol.NpcVisit.class).getLast().npc);
        buy(match, ANN, 0, 0, ticket);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        buy(match, ANN, 0, 0, ticket);
        assertEquals(RICH, coins(ANN));
        assertEquals(List.of(), item(ANN, 0).enchants());
    }

    @Test
    void whatIsPickedUpWithTheWindowOpenGetsOffersOfItsOwnToo() {
        var match = enchanting(ANN);
        var first = item(ANN, 0);
        var at = hero(ANN).getComponent(TransformComponent.class).orElseThrow().pos;
        var drop = Item.spawn(match.world(), ItemInstance.plain(Armor.IRONCLAD_CHESTPLATE), at.x, at.y);
        // A new item cannot be taken for half a second.
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        outbox.clear();
        click(match, ANN, drop.getComponent(NetIdComponent.class).orElseThrow().id());
        match.tick(Network.TICK);
        assertNotEquals(first.offers(), item(ANN, 1).offers(), "a twin, with offers no player could know before");
        var last = outbox.to(ANN, Protocol.InventoryState.class).getLast().cells;
        assertEquals(3, last[1].offers.length);
        assertSame(first, item(ANN, 0));
        assertTrue(match.takeSaveDue());
    }

    @Test
    void offersGoWithAnItemIntoAnotherHerosHands() {
        var match = enchanting(ANN, BOB);
        var chestplate = item(ANN, 0);
        move(match, ANN, 0, 5);
        match.handle(ANN, Asks.drop(players.get(ANN), 5));
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        var lying = match.world().first(ItemComponent.class).orElseThrow();
        click(match, BOB, lying.getComponent(NetIdComponent.class).orElseThrow().id());
        match.tick(Network.TICK);
        assertSame(chestplate, item(BOB, 1));
        buy(match, BOB, 1, 0, chestplate.offers().ticket());
        assertEquals(List.of(chestplate.offers().list().getFirst()), item(BOB, 1).enchants());
    }

    /**
     * Buys whatever is offered until nothing is: once all places are taken only better levels are, each in the place of
     * the lower one and at its full price.
     */
    @Test
    void aFullItemIsSoldOnlyBetterLevelsUntilNothingIsLeft() {
        var match = enchanting(ANN);
        int upgrades = 0;
        while (!item(ANN, 0).offers().list().isEmpty()) {
            var before = item(ANN, 0);
            var offer = before.offers().list().getFirst();
            boolean full = before.enchants().size() == ItemInstance.MAX_ENCHANTS;
            if (full) for (var any : before.offers().list())
                assertTrue(before.level(any.def()) > 0 && any.level() > before.level(any.def()), any.toString());
            int coins = coins(ANN);
            buy(match, ANN, 0, 0, before.offers().ticket());
            var after = item(ANN, 0);
            assertNotSame(before, after);
            assertEquals(coins - offer.price(), coins(ANN));
            assertEquals(offer.level(), after.level(offer.def()));
            if (full) {
                upgrades++;
                assertEquals(ItemInstance.MAX_ENCHANTS, after.enchants().size());
            }
        }
        assertTrue(upgrades > 0);
        for (Enchant e : item(ANN, 0).enchants()) assertEquals(e.def().maxLevel(), e.level());
        assertFalse(item(ANN, 0).level(Enchantments.PROTECTION) > 0 && item(ANN, 0).level(Enchantments.THORNS) > 0);
        outbox.clear();
        match.takeSaveDue();
        int left = coins(ANN);
        buy(match, ANN, 0, 0, ticket(ANN, 0));
        assertEquals(left, coins(ANN));
        assertTrue(outbox.to(ANN).isEmpty());
    }
}
