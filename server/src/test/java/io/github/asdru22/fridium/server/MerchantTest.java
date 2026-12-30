package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.npc.NpcComponent;
import io.github.asdru22.fridium.components.npc.VisitComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.level.Marker;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.content.level.PlacedProp;
import io.github.asdru22.fridium.content.npcs.Npcs;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.server.start.HeroStart;
import io.github.asdru22.fridium.strings.Txt;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Merchants and the windows of NPCs, in a whole {@link Match}.
 */
class MerchantTest {
    private static final int ANN = 1, BOB = 2, CAT = 3;
    private static final RoomId ROOM = RoomId.spine(2);
    private static final int RICH = 1_000_000;
    /**
     * Flat grass: the heroes appear on its left, the merchant stands a tile from them.
     */
    private static final Level LEVEL = level(new PlacedProp(Props.NPC, 2, 1, Npcs.MERCHANT.id()));

    private final RecordingOutbox outbox = new RecordingOutbox(ANN, BOB, CAT);
    private final IntMap<Player> players = new IntMap<>();
    private LevelState state = new LevelState(7);

    private static Level level(PlacedProp... props) {
        var b = Level.builder(16, 4);
        for (int f = 0; f < 16; f++) for (int g = 0; g < 4; g++) b.column(f, g, Blocks.stack(Blocks.GRASS));
        b.mark(new Marker(MarkerKind.HERO, 1, 1));
        for (var prop : props) b.place(prop);
        return b.build();
    }

    private Match match(LevelRules rules) {
        return new Match(new Place(ROOM, LEVEL, Map.of(), null, rules), state, PartySize.SOLO, outbox,
            new SplittableRandom(1), new GameRecord());
    }

    /**
     * A match with the players of {@code connections} in it, all rich, after its first tick.
     */
    private Match with(int... connections) {
        var match = match(LevelRules.RUN);
        for (int c : connections) join(match, c, HeroClass.values()[c - 1]);
        match.tick(Network.TICK);
        return match;
    }

    private void join(Match match, int connection, HeroClass hero) {
        var player = new Player("pc" + connection, "p" + connection, HeroSheet.of(HeroStart.basic(hero)));
        player.sheet.setCoins(RICH);
        players.put(connection, player);
        match.enter(connection, player);
    }

    private static Entity npc(Match match) {
        return match.world().first(NpcComponent.class).orElseThrow();
    }

    private static int id(Match match) {
        return npc(match).getComponent(NetIdComponent.class).orElseThrow().id();
    }

    private void click(Match match, int connection) {
        var interact = new Protocol.Interact();
        interact.id = id(match);
        match.handle(connection, interact);
    }

    /**
     * A match in which every player of {@code connections} has the merchant's window open, and nothing sent yet.
     */
    private Match trading(int... connections) {
        var match = with(connections);
        for (int c : connections) click(match, c);
        match.tick(Network.TICK);
        for (int c : connections) assertTrue(visits(c), "window of " + c);
        outbox.clear();
        match.takeSaveDue();
        return match;
    }

    private boolean visits(int connection) {
        return players.get(connection).hero.hasComponent(VisitComponent.class);
    }

    private void buy(Match match, int connection, int npc, int entry) {
        var buy = new Protocol.BuyItem();
        buy.npc = npc;
        buy.entry = entry;
        match.handle(connection, buy);
    }

    private void buy(Match match, int connection, int entry) {
        buy(match, connection, id(match), entry);
    }

    private void place(int connection, float f, float g) {
        var at = players.get(connection).hero.getComponent(TransformComponent.class).orElseThrow().pos;
        at.set(f, g, at.z);
    }

    private int coins(int connection) {
        return players.get(connection).sheet.progress().coins();
    }

    private long carried(int connection) {
        var inventory = players.get(connection).sheet.inventory();
        long n = 0;
        for (int i = 0; i < InventoryComponent.BAG; i++)
            if (inventory.get(i).isPresent()) n++;
        return n;
    }

    private Stock stock() {
        return state.stock(LEVEL.props(Props.NPC).getFirst()).orElseThrow();
    }

    private Protocol.StockState lastStock(int connection) {
        return outbox.to(connection, Protocol.StockState.class).getLast();
    }

    private void assertNothingBought(int connection, long carried) {
        assertEquals(RICH, coins(connection));
        assertEquals(carried, carried(connection));
        for (int i = 0; i < stock().size(); i++) assertFalse(stock().sold(i), "entry " + i);
    }

    @Test
    void aClickInReachOpensTheWindowOnceWithTheStockBeforeIt() {
        var match = with(ANN);
        outbox.clear();
        click(match, ANN);
        click(match, ANN);
        match.tick(Network.TICK);
        click(match, ANN);
        match.tick(Network.TICK);
        var visits = outbox.to(ANN, Protocol.NpcVisit.class);
        assertEquals(1, visits.size());
        assertEquals(id(match), visits.getFirst().npc);
        assertEquals(Npcs.MERCHANT.id(), visits.getFirst().kind);
        var kinds = outbox.kindsTo(ANN);
        assertTrue(kinds.indexOf(Protocol.StockState.class) < kinds.indexOf(Protocol.NpcVisit.class));
        var shown = lastStock(ANN);
        assertEquals(id(match), shown.npc);
        assertEquals(3, shown.items.length);
        for (int i = 0; i < 3; i++) {
            assertEquals(stock().item(i), ItemInstance.of(shown.items[i]));
            assertEquals(stock().price(i), shown.prices[i]);
        }
    }

    @Test
    void aClickOutOfReachOpensNothing() {
        var match = with(ANN);
        place(ANN, 5, 1);
        click(match, ANN);
        match.tick(Network.TICK);
        assertFalse(visits(ANN));
        assertTrue(outbox.to(ANN, Protocol.NpcVisit.class).isEmpty());
    }

    @Test
    void walkingAwayClosesItButAStepOrAJumpDoesNot() {
        var match = trading(ANN);
        place(ANN, 4, 1);
        players.get(ANN).hero.getComponent(TransformComponent.class).orElseThrow().pos.z += 1.3f;
        match.tick(Network.TICK);
        assertTrue(visits(ANN));
        place(ANN, 6, 1);
        match.tick(Network.TICK);
        assertFalse(visits(ANN));
        var closed = outbox.to(ANN, Protocol.NpcVisit.class);
        assertEquals(1, closed.size());
        assertEquals(Protocol.NpcVisit.NONE, closed.getFirst().npc);
        long before = carried(ANN);
        buy(match, ANN, 0);
        assertNothingBought(ANN, before);
    }

    @Test
    void aPlayerMayCloseItAndOpenItAgain() {
        var match = trading(ANN);
        match.handle(ANN, new Protocol.LeaveNpc());
        assertFalse(visits(ANN));
        match.tick(Network.TICK);
        assertTrue(outbox.to(ANN, Protocol.NpcVisit.class).isEmpty(), "its client closed it itself");
        long before = carried(ANN);
        buy(match, ANN, 0);
        assertNothingBought(ANN, before);
        click(match, ANN);
        match.tick(Network.TICK);
        assertTrue(visits(ANN));
    }

    @Test
    void buyingSwapsCoinsForAPlainItemTellsEveryoneLookingAndIsSavedAtOnce() {
        var match = trading(ANN, BOB);
        long before = carried(ANN);
        var bought = stock().item(1);
        buy(match, ANN, 1);
        assertEquals(RICH - Math.round(2.4f * bought.def().value()), coins(ANN));
        assertEquals(before + 1, carried(ANN));
        var sheet = players.get(ANN).sheet;
        assertTrue(IntStream.range(0, InventoryComponent.BAG).mapToObj(sheet.inventory()::get)
            .anyMatch(item -> item.filter(bought::equals).isPresent()), "a plain " + bought);
        assertTrue(stock().sold(1));
        for (int c : new int[]{ANN, BOB}) {
            var shown = lastStock(c);
            assertNull(shown.items[1]);
            assertNotNull(shown.items[0]);
            assertNotNull(shown.items[2]);
        }
        assertEquals(1, outbox.to(ANN, Protocol.InventoryState.class).size());
        assertEquals(1, outbox.to(ANN, Protocol.ProgressState.class).size());
        assertTrue(match.takeSaveDue());
        assertFalse(match.takeSaveDue());
    }

    @Test
    void aStockIsNotSentToThoseNotLooking() {
        var match = with(ANN, BOB);
        click(match, ANN);
        match.tick(Network.TICK);
        buy(match, ANN, 0);
        assertTrue(outbox.to(BOB, Protocol.StockState.class).isEmpty());
    }

    @Test
    void theFirstOfTwoInOneTickGetsItAndTheOtherKeepsItsCoins() {
        var match = trading(ANN, BOB);
        long before = carried(BOB);
        buy(match, BOB, 2);
        buy(match, ANN, 2);
        assertTrue(coins(BOB) < RICH);
        assertEquals(RICH, coins(ANN));
        assertEquals(before + 1, carried(BOB));
        assertEquals(Txt.TRADE_GONE, outbox.to(ANN, Protocol.Denied.class).getFirst().reason);
        assertFalse(stock().sold(0) || stock().sold(1), "never its neighbour");
    }

    @Test
    void aFullBagIsRefused() {
        var match = trading(ANN);
        var sheet = players.get(ANN).sheet;
        sheet.give(ItemInstance.plain(PaladinWeapons.DULL_SWORD), 1000);
        long before = carried(ANN);
        buy(match, ANN, 0);
        assertNothingBought(ANN, before);
        assertEquals(Txt.TRADE_BAG_FULL, outbox.to(ANN, Protocol.Denied.class).getFirst().reason);
        assertFalse(match.takeSaveDue());
    }

    @Test
    void oneCoinTooFewIsRefusedAndExactlyEnoughIsNot() {
        var match = trading(ANN);
        var sheet = players.get(ANN).sheet;
        int price = stock().price(0);
        long before = carried(ANN);
        sheet.setCoins(price - 1);
        buy(match, ANN, 0);
        assertEquals(price - 1, coins(ANN));
        assertEquals(before, carried(ANN));
        assertFalse(stock().sold(0));
        assertEquals(Txt.TRADE_TOO_POOR, outbox.to(ANN, Protocol.Denied.class).getFirst().reason);
        sheet.setCoins(price);
        buy(match, ANN, 0);
        assertEquals(0, coins(ANN));
        assertEquals(before + 1, carried(ANN));
    }

    @Test
    void nonsenseFromAClientDoesNothing() {
        var match = trading(ANN);
        long before = carried(ANN);
        for (int entry : new int[]{-1, 3, Integer.MAX_VALUE, Integer.MIN_VALUE}) buy(match, ANN, entry);
        buy(match, ANN, id(match) + 1, 0);
        buy(match, ANN, -1, 0);
        assertNothingBought(ANN, before);
        assertTrue(outbox.to(ANN, Protocol.Denied.class).isEmpty());
    }

    @Test
    void aDyingHeroBuysNothingAndItsWindowCloses() {
        var match = trading(ANN, BOB);
        long before = carried(ANN);
        players.get(ANN).hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        match.tick(Network.TICK);
        assertFalse(visits(ANN));
        assertEquals(Protocol.NpcVisit.NONE, outbox.to(ANN, Protocol.NpcVisit.class).getLast().npc);
        buy(match, ANN, 0);
        click(match, ANN);
        for (int i = 0; i < 5 * Network.TICK_RATE; i++) match.tick(Network.TICK);
        buy(match, ANN, 0);
        click(match, ANN);
        match.handle(ANN, new Protocol.LeaveNpc());
        match.tick(Network.TICK);
        assertNothingBought(ANN, before);
        assertEquals(1, outbox.to(ANN, Protocol.NpcVisit.class).size());
    }

    @Test
    void aPlayerWhoLeavesWithTheWindowOpenKeepsWhatItBoughtAndNothingIsSentToIt() {
        var match = trading(ANN, BOB);
        buy(match, ANN, 0);
        int left = coins(ANN);
        match.leave(ANN);
        outbox.clear();
        buy(match, BOB, 1);
        match.tick(Network.TICK);
        assertTrue(outbox.to(ANN).isEmpty());
        assertEquals(left, coins(ANN));
        assertTrue(stock().sold(0) && stock().sold(1));
    }

    @Test
    void theMerchantOfARoomThePartyComesBackToIsAsItLeftIt() {
        var match = trading(ANN);
        buy(match, ANN, 0);
        var player = match.leave(ANN).orElseThrow();
        match.arrive(ANN, player, null);
        outbox.clear();
        match.tick(Network.TICK);
        assertFalse(visits(ANN), "the window closed with the room");
        click(match, ANN);
        match.tick(Network.TICK);
        assertNull(lastStock(ANN).items[0]);
        assertNotNull(lastStock(ANN).items[1]);
    }

    @Test
    void whatWasBoughtStaysBoughtInASaveHoweverManyComeBack() {
        var match = trading(ANN);
        buy(match, ANN, 1);
        var items = Arrays.asList(state.toSave(ROOM).stocks[0].items);
        state = LevelState.restore(7, state.toSave(ROOM));
        with(ANN, BOB, CAT);
        assertEquals(3, stock().size(), "as many as when the party first came");
        for (int i = 0; i < 3; i++) {
            assertEquals(items.get(i).toItem(), stock().item(i));
            assertEquals(i == 1, stock().sold(i));
        }
    }

    @Test
    void theStockIsRolledOnceForThePartyAndSavedAtOnce() {
        var match = match(LevelRules.RUN);
        assertTrue(state.stock(LEVEL.props(Props.NPC).getFirst()).isEmpty(), "nobody is there yet");
        join(match, ANN, HeroClass.MAGE);
        join(match, BOB, HeroClass.ARCHER);
        match.tick(Network.TICK);
        assertTrue(match.takeSaveDue());
        assertEquals(5, stock().size());
        var first = stock();
        join(match, CAT, HeroClass.ROUGE);
        match.tick(Network.TICK);
        assertSame(first, stock());
        for (int i = 0; i < first.size(); i++) assertEquals(ROOM.depth(), first.item(i).level(), "of the depth's level");
    }

    @Test
    void sellingGivesTheMerchantNothing() {
        var match = trading(ANN);
        buy(match, ANN, 0);
        for (int cell = 0; cell < InventoryComponent.BAG; cell++) match.handle(ANN, Asks.sell(players.get(ANN), cell));
        assertEquals(0, carried(ANN));
        assertTrue(stock().sold(0));
        assertEquals(3, stock().size());
        assertTrue(coins(ANN) < RICH);
    }

    @Test
    void theLobbyHasNoNpc() {
        for (var rules : List.of(LevelRules.LOBBY, LevelRules.NEW_LOBBY))
            assertTrue(match(rules).world().first(NpcComponent.class).isEmpty());
    }

    @Test
    void nothingCanTargetOrHurtAnNpc() {
        var match = with(ANN);
        var npc = npc(match);
        assertFalse(npc.hasComponent(HealthComponent.class));
        assertFalse(npc.hasComponent(TeamComponent.class));
        assertFalse(new HitResolver(new SplittableRandom(1), new GameRecord())
            .canHit(players.get(ANN).hero, npc));
    }
}
