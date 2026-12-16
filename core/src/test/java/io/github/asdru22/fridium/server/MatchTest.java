package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.skills.CommonSkills;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.net.RecordingOutbox;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class MatchTest {
    private static final int ME = 1;
    private static final int STRANGER = 2;
    private static final int FRIEND = 3;
    /**
     * Ticks a dying hero takes at most before it is despawned; far more than the death animation.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ME, FRIEND);
    private final IntMap<Player> players = new IntMap<>();
    private final GameRecord record = new GameRecord();

    /**
     * A lobby match on an empty room with only {@link #ME} in it, already entered.
     */
    private Match entered() {
        return entered("#####", "#.P.#", "#####");
    }

    private Match entered(String... rows) {
        return entered(true, rows);
    }

    /**
     * A match outside the lobby, or in it, on an empty room with each of {@code connections} in it, already entered.
     */
    private Match game(boolean lobby, int... connections) {
        var heroes = HeroClass.values();
        for (int i = 0; i < connections.length; i++) {
            var sheet = HeroSheet.of(HeroStart.basic(heroes[i % heroes.length]));
            players.put(connections[i], new Player("p" + connections[i], sheet));
            record.join(connections[i], "p" + connections[i], heroes[i % heroes.length], 0);
        }
        var match = new Match("test", Level.parse("#####", "#.P.#", "#####"), outbox, players, new SplittableRandom(1),
            record, lobby);
        for (int connection : connections) match.enter(connection);
        return match;
    }

    private Match entered(boolean lobby, String... rows) {
        players.put(ME, new Player("me", HeroSheet.of(HeroStart.basic(HeroClass.values()[0]))));
        var match = new Match("test", Level.parse(rows), outbox, players, new SplittableRandom(1), record, lobby);
        match.enter(ME);
        return match;
    }

    private static void kill(Player player) {
        player.hero.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
    }

    private List<Protocol.GameSummary> summaries() {
        return outbox.to(RecordingOutbox.ALL, Protocol.GameSummary.class);
    }

    private Player me() {
        return players.get(ME);
    }

    /**
     * Puts a plain helmet in the bag and returns its cell.
     */
    private int storeHelmet() {
        var item = ItemInstance.plain(Helmets.IRON_HELMET);
        var inventory = me().sheet.inventory();
        assertTrue(inventory.store(item));
        for (int i = 0; i < InventoryComponent.CELLS; i++) if (inventory.get(i) == item) return i;
        throw new AssertionError("Helmet not stored");
    }

    @Test
    void enteringSendsTheLevelThenTheHeroThenTheWholeSheet() {
        entered();
        assertEquals(List.of(Protocol.LevelData.class, Protocol.Welcome.class, Protocol.SkillState.class,
            Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ME));
        assertNotNull(me().hero);
    }

    @Test
    void aDeadHeroIsReplacedAndTheClientWelcomedToTheNewOne() {
        var match = entered();
        var first = me().hero;
        int firstId = outbox.to(ME, Protocol.Welcome.class).getFirst().heroId;
        outbox.clear();
        first.getComponent(HealthComponent.class).orElseThrow().hurt(Double.MAX_VALUE);
        for (int i = 0; i < DEATH_TICKS && outbox.to(ME, Protocol.Welcome.class).isEmpty(); i++) match.tick(Network.TICK);

        var welcomes = outbox.to(ME, Protocol.Welcome.class);
        assertEquals(1, welcomes.size());
        assertNotEquals(firstId, welcomes.getFirst().heroId);
        assertNotSame(first, me().hero);
    }

    @Test
    void sellingPaysAndSendsTheInventoryAndCoins() {
        var match = entered();
        int cell = storeHelmet();
        outbox.clear();

        var sell = new Protocol.SellItem();
        sell.cell = cell;
        assertTrue(match.handle(ME, sell));

        assertNull(me().sheet.inventory().get(cell));
        assertEquals(Helmets.IRON_HELMET.value(), me().sheet.progress().coins());
        assertEquals(List.of(Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ME));
    }

    @Test
    void messagesFromAConnectionWithNoPlayerChangeNothing() {
        var match = entered();
        int cell = storeHelmet();
        outbox.clear();
        var sell = new Protocol.SellItem();
        sell.cell = cell;
        assertTrue(match.handle(STRANGER, sell));
        assertNotNull(me().sheet.inventory().get(cell));
        assertTrue(outbox.to(ME).isEmpty());
        assertTrue(outbox.to(STRANGER).isEmpty());
    }

    @Test
    void movingAnItemSwapsTheCellsAndSendsTheInventory() {
        var match = entered();
        int from = storeHelmet();
        int to = from + 1;
        outbox.clear();

        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = to;
        match.handle(ME, move);

        assertNull(me().sheet.inventory().get(from));
        assertNotNull(me().sheet.inventory().get(to));
        assertEquals(List.of(Protocol.InventoryState.class), outbox.kindsTo(ME));
    }

    @Test
    void movingAnItemIntoASlotThatDoesNotTakeItSendsNothing() {
        var match = entered();
        int from = storeHelmet();
        outbox.clear();

        var move = new Protocol.MoveItem();
        move.from = from;
        move.to = InventoryComponent.slotCell(EquipSlot.BOOTS);
        match.handle(ME, move);

        assertNotNull(me().sheet.inventory().get(from));
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void unlockingASkillSpendsPointsAndSendsTheSkills() {
        var match = entered();
        match.gainXp(ME, 1_000_000);
        int points = me().sheet.skills().points();
        outbox.clear();

        var unlock = new Protocol.UnlockSkill();
        unlock.id = CommonSkills.DAMAGE.id();
        match.handle(ME, unlock);

        assertTrue(me().sheet.skills().has(CommonSkills.DAMAGE));
        assertEquals(points - CommonSkills.DAMAGE.cost(), me().sheet.skills().points());
        assertEquals(List.of(Protocol.SkillState.class), outbox.kindsTo(ME));
    }

    @Test
    void enchantingSendsTheInventoryAndAnEmptyCellIsRefused() {
        var match = entered();
        int cell = storeHelmet();
        outbox.clear();
        var enchant = new Enchant(Enchantments.PROTECTION, 1);

        assertFalse(match.enchant(ME, cell + 1, enchant), "empty cell");
        assertFalse(match.enchant(STRANGER, cell, enchant), "no such player");
        assertTrue(outbox.to(ME).isEmpty());
        assertTrue(match.enchant(ME, cell, enchant));
        assertEquals(List.of(Protocol.InventoryState.class), outbox.kindsTo(ME));
    }

    @Test
    void clickingAnItemInReachPicksItUp() {
        var match = entered("#####", "#PI.#", "#####");
        // A new item cannot be taken for half a second.
        for (int i = 0; i < Network.TICK_RATE; i++) match.tick(Network.TICK);
        int itemId = -1;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == NetKind.ITEM) itemId = e.id;
        assertNotEquals(-1, itemId, "item in no snapshot");
        outbox.clear();

        var interact = new Protocol.Interact();
        interact.id = itemId;
        match.handle(ME, interact);
        match.tick(Network.TICK);

        assertEquals(itemId, outbox.to(ME, Protocol.PickedUp.class).getFirst().id);
        var inventory = me().sheet.inventory();
        boolean stored = false;
        for (int i = 0; i < InventoryComponent.BAG; i++)
            stored |= inventory.get(i) != null && inventory.get(i).def() == WarriorWeapons.DULL_SWORD;
        assertTrue(stored);
    }

    @Test
    void aPlayerWithoutABodyCannotSell() {
        var match = entered();
        int cell = storeHelmet();
        // No body in the world, as between a death and the respawn.
        match.leave(me());
        match.tick(0);
        players.get(ME).hero = null;
        outbox.clear();

        var sell = new Protocol.SellItem();
        sell.cell = cell;
        match.handle(ME, sell);

        assertNotNull(me().sheet.inventory().get(cell));
        assertTrue(outbox.to(ME).isEmpty());
    }

    @Test
    void xpForAPlayerWhoLeftIsDropped() {
        var match = entered();
        match.leave(me());
        players.remove(ME);
        outbox.clear();
        match.gainXp(ME, 100);
        match.tick(Network.TICK);
        assertTrue(outbox.to(ME).isEmpty(), "no XP, no respawn");
    }

    @Test
    void outsideTheLobbyTheLastHeroDyingEndsTheGameWithNoRespawn() {
        var match = game(false, ME);
        outbox.clear();
        kill(me());
        for (int i = 0; i < DEATH_TICKS && !match.over(); i++) match.tick(Network.TICK);

        assertTrue(match.over());
        assertTrue(outbox.to(ME, Protocol.Welcome.class).isEmpty(), "no respawn");
        var summary = summaries();
        assertEquals(1, summary.size());
        assertEquals(1, summary.getFirst().players[0].deaths);
        assertEquals("p" + ME, summary.getFirst().players[0].name);
    }

    @Test
    void theGameGoesOnWhileAnyHeroLives() {
        var match = game(false, ME, FRIEND);
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertFalse(match.over());
        assertTrue(summaries().isEmpty());

        kill(players.get(FRIEND));
        for (int i = 0; i < DEATH_TICKS && !match.over(); i++) match.tick(Network.TICK);
        assertTrue(match.over());
        assertEquals(1, summaries().size());
    }

    @Test
    void aPlayerLeavingCountsAsDeadForTheEnd() {
        var match = game(false, ME, FRIEND);
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        match.leave(players.remove(FRIEND));
        match.tick(Network.TICK);
        match.tick(Network.TICK);
        assertTrue(match.over());
    }

    @Test
    void theLobbyNeverEnds() {
        var match = game(true, ME);
        kill(me());
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertFalse(match.over());
        assertTrue(summaries().isEmpty());
        assertEquals(0, record.summary().players[0].deaths, "nothing in the lobby is recorded");
    }

    @Test
    void anEndedMatchSendsNothingMore() {
        var match = game(false, ME);
        kill(me());
        for (int i = 0; i < DEATH_TICKS && !match.over(); i++) match.tick(Network.TICK);
        outbox.clear();
        match.tick(Network.TICK);
        assertTrue(outbox.to(RecordingOutbox.ALL).isEmpty());
        assertTrue(outbox.to(ME).isEmpty());
    }

    /**
     * Network id of the door in the newest snapshots.
     */
    private Protocol.EntityState door() {
        Protocol.EntityState door = null;
        for (int to : new int[]{RecordingOutbox.ALL, ME})
            for (var snapshot : outbox.to(to, Protocol.Snapshot.class))
                for (var e : snapshot.entities) if (e.kind == NetKind.DOOR) door = e;
        assertNotNull(door, "door in no snapshot");
        return door;
    }

    private void click(Match match, int id) {
        var interact = new Protocol.Interact();
        interact.id = id;
        match.handle(ME, interact);
        match.tick(Network.TICK);
    }

    @Test
    void clickingAnOpenDoorInReachLeadsWhereItsMarkerSays() {
        var match = entered("#####", "#PD.#", "#####");
        match.tick(Network.TICK);
        assertNull(match.crossing());
        click(match, door().id);
        assertEquals(Level.PARSED_DOOR, match.crossing());
    }

    @Test
    void aDoorWaitingForSomeoneStaysShutAndSaysForWhom() {
        var match = entered("#####", "#PD.#", "#####");
        match.await(List.of("Bob"));
        match.tick(Network.TICK);
        assertArrayEquals(new String[]{"Bob"}, door().waiting);
        click(match, door().id);
        assertNull(match.crossing());

        match.await(List.of());
        match.tick(Network.TICK);
        assertArrayEquals(new String[0], door().waiting);
        click(match, door().id);
        assertEquals(Level.PARSED_DOOR, match.crossing());
    }

    @Test
    void aDoorOutOfReachStaysShut() {
        var match = entered("########", "#P....D#", "########");
        match.tick(Network.TICK);
        click(match, door().id);
        assertNull(match.crossing());
    }

    @Test
    void aHeroDyingOutsideTheLobbyLeavesAGraveWhereItFell() {
        var match = game(false, ME, FRIEND);
        var at = me().hero.getComponent(TransformComponent.class)
            .orElseThrow().pos.cpy();
        kill(me());
        match.tick(Network.TICK);
        var grave = me().grave;
        assertNotNull(grave);
        assertEquals("test", grave.map());
        assertEquals(at.x, grave.f(), 0.5f);
        assertEquals(at.y, grave.g(), 0.5f);
    }

    @Test
    void aDeadHeroGetsNoBodyInTheLobbyAndItsPlayerWatches() {
        players.put(ME, new Player("me", HeroSheet.of(HeroStart.basic(HeroClass.values()[0])),
            new Grave("cave", 1, 1, 1)));
        var match = new Match(MapFiles.LOBBY, Level.parse("#####", "#.P.#", "#####"), outbox, players,
            new SplittableRandom(1), record, true);
        match.enter(ME);
        for (int i = 0; i < DEATH_TICKS; i++) match.tick(Network.TICK);
        assertTrue(outbox.to(ME, Protocol.Welcome.class).isEmpty(), "never spawned, never respawned");
        assertEquals(List.of(Protocol.LevelData.class, Protocol.SkillState.class, Protocol.InventoryState.class,
            Protocol.ProgressState.class), outbox.kindsTo(ME).subList(0, 4));
    }

    @Test
    void aHeroDyingInTheLobbyLeavesNoGrave() {
        var match = game(true, ME);
        kill(me());
        match.tick(Network.TICK);
        assertNull(me().grave);
    }
}
