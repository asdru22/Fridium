package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.content.items.WarriorWeapons;
import io.github.asdru22.fridium.content.skills.CommonSkills;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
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
    /**
     * Ticks a dying hero takes at most before it is despawned; far more than the death animation.
     */
    private static final int DEATH_TICKS = 10 * Network.TICK_RATE;
    private final RecordingOutbox outbox = new RecordingOutbox(ME);
    private final IntMap<Player> players = new IntMap<>();

    /**
     * A match on an empty room with only {@link #ME} in it, already entered, and nothing sent yet.
     */
    private Match entered(boolean playtest) {
        return entered(playtest, "#####", "#.P.#", "#####");
    }

    private Match entered(boolean playtest, String... rows) {
        players.put(ME, new Player("me", new HeroSheet(HeroClass.values()[0], HeroStart.BASIC)));
        var match = new Match(Level.parse(rows), outbox, players, new SplittableRandom(1),
            playtest);
        match.enter(ME);
        return match;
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
        entered(false);
        assertEquals(List.of(Protocol.LevelData.class, Protocol.Welcome.class, Protocol.SkillState.class,
            Protocol.InventoryState.class, Protocol.ProgressState.class), outbox.kindsTo(ME));
        assertNotNull(me().hero);
    }

    @Test
    void aDeadHeroIsReplacedAndTheClientWelcomedToTheNewOne() {
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false);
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
        var match = entered(false, "#####", "#PI.#", "#####");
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
        var match = entered(false);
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
        var match = entered(false);
        match.leave(me());
        players.remove(ME);
        outbox.clear();
        match.gainXp(ME, 100);
        match.tick(Network.TICK);
        assertTrue(outbox.to(ME).isEmpty(), "no XP, no respawn");
    }

    @Test
    void debugEnchantingWorksOnlyInPlaytests() {
        for (boolean playtest : new boolean[]{false, true}) {
            players.clear();
            var match = entered(playtest);
            int cell = storeHelmet();
            outbox.clear();
            var enchant = new Protocol.DebugEnchant();
            enchant.cell = cell;
            enchant.enchant = Enchantments.PROTECTION.id();
            match.handle(ME, enchant);
            assertEquals(playtest ? 1 : 0, me().sheet.inventory().get(cell).level(Enchantments.PROTECTION),
                "playtest " + playtest);
            assertEquals(playtest, !outbox.to(ME, Protocol.InventoryState.class).isEmpty(), "playtest " + playtest);
        }
    }
}
