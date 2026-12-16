package io.github.asdru22.fridium.server;

import com.badlogic.gdx.utils.IntMap;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.enchantments.Enchantments;
import io.github.asdru22.fridium.content.items.Helmets;
import io.github.asdru22.fridium.items.ItemInstance;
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
        players.put(ME, new Player("me", new HeroSheet(HeroClass.values()[0], HeroStart.BASIC)));
        var match = new Match(Level.parse("#####", "#.P.#", "#####"), outbox, players, new SplittableRandom(1),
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
