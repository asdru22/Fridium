package io.github.asdru22.fridium.systems.render.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.Chestplates;
import io.github.asdru22.fridium.content.items.PaladinWeapons;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Against a server's inventory whose every change is sent as the game sends it.
 */
class EnchantChoiceTest {
    private static final int ENCHANTER = 7, NONE = EnchantChoice.NONE;
    private static final int WEAPON = InventoryComponent.slotCell(EquipSlot.WEAPON);
    private final InventoryComponent server = new InventoryComponent(HeroClass.PALADIN);
    private final InventoryComponent mirror = new InventoryComponent(HeroClass.PALADIN);
    private final List<Protocol.BuyOffer> sent = new ArrayList<>();
    private final EnchantChoice choice = new EnchantChoice(mirror, sent::add);

    /**
     * Two chestplates in the bag, a sword worn and a chestplate no enchanter saw.
     */
    @BeforeEach
    void open() {
        server.store(ItemInstance.plain(PaladinWeapons.DULL_SWORD).seen(3));
        server.move(0, WEAPON);
        server.store(ItemInstance.plain(Chestplates.IRON_CHESTPLATE).seen(1));
        server.store(ItemInstance.plain(Chestplates.IRON_CHESTPLATE).seen(2));
        server.store(ItemInstance.plain(Chestplates.IRON_CHESTPLATE));
        report();
        choice.visit(ENCHANTER);
    }

    private void report() {
        mirror.sync(server.data());
        choice.inventoryChanged();
    }

    /**
     * The server grants the last purchase asked for.
     */
    private void grant() {
        var buy = sent.getLast();
        server.enchant(buy.cell, server.get(buy.cell).flatMap(i -> i.offer(buy.offer, buy.ticket)).orElseThrow());
        report();
    }

    @Test
    void thePurchaseNamesCellOfferAndTicket() {
        assertFalse(choice.canAsk());
        choice.chooseOffer(0);
        choice.buy();
        choice.choose(WEAPON);
        assertFalse(choice.canAsk(), "an item alone is no purchase");
        choice.buy();
        assertTrue(sent.isEmpty());
        choice.chooseOffer(2);
        choice.buy();
        var buy = sent.getFirst();
        assertEquals(ENCHANTER, buy.npc);
        assertEquals(WEAPON, buy.cell);
        assertEquals(2, buy.offer);
        assertEquals(server.get(WEAPON).orElseThrow().offers().ticket(), buy.ticket);
    }

    @Test
    void onlyItemsWithOffersCanBeChosenAndOnlyOffersThatAreThere() {
        for (int cell : new int[]{2, 3, -1, InventoryComponent.CELLS}) {
            choice.choose(cell);
            assertEquals(NONE, choice.cell(), "cell " + cell);
            assertEquals(List.of(), choice.offers());
        }
        choice.choose(0);
        for (int offer : new int[]{-1, 3}) choice.chooseOffer(offer);
        assertEquals(NONE, choice.offer());
    }

    @Test
    void aDoubleClickAsksOnceAndAfterTheAnswerNoOfferIsChosen() {
        choice.choose(0);
        choice.chooseOffer(1);
        choice.buy();
        choice.buy();
        // Something else in the bag changed meanwhile: no answer yet.
        server.remove(2);
        report();
        assertFalse(choice.canAsk());
        choice.chooseOffer(0);
        assertEquals(1, choice.offer(), "what was asked for");
        grant();
        assertEquals(0, choice.cell(), "the same item, now enchanted");
        assertEquals(1, choice.item().orElseThrow().enchants().size());
        assertEquals(NONE, choice.offer());
        choice.buy();
        assertEquals(1, sent.size());
        choice.chooseOffer(0);
        choice.buy();
        assertNotEquals(sent.get(0).ticket, sent.get(1).ticket);
    }

    @Test
    void aRefusalAllowsAnotherTry() {
        choice.choose(0);
        choice.chooseOffer(1);
        choice.buy();
        choice.refused();
        assertTrue(choice.canAsk());
        assertEquals(1, choice.offer());
    }

    @Test
    void theChoiceFollowsAnItemThatMovesAndNeverFallsOnWhatTookItsPlace() {
        choice.choose(0);
        choice.chooseOffer(1);
        int ticket = choice.item().orElseThrow().offers().ticket();
        server.move(0, 1);
        report();
        assertEquals(1, choice.cell());
        assertEquals(1, choice.offer());
        choice.buy();
        assertEquals(1, sent.getLast().cell);
        assertEquals(ticket, sent.getLast().ticket);
        // The click was too late: it moved again before.
        server.move(1, 9);
        report();
        assertEquals(9, choice.cell());
        assertTrue(choice.canAsk());
    }

    @Test
    void anItemSoldIsNoLongerChosenNorIsItsTwin() {
        choice.choose(0);
        choice.chooseOffer(1);
        server.remove(0);
        report();
        assertEquals(NONE, choice.cell());
        assertFalse(choice.canAsk());
        // Another chestplate, picked up into the free cell.
        server.store(ItemInstance.plain(Chestplates.IRON_CHESTPLATE).seen(8));
        report();
        assertEquals(NONE, choice.cell());
    }

    @Test
    void anotherVisitStartsAfresh() {
        choice.choose(0);
        choice.chooseOffer(1);
        choice.buy();
        choice.visit(Protocol.NpcVisit.NONE);
        choice.visit(ENCHANTER + 1);
        assertEquals(NONE, choice.cell());
        choice.choose(1);
        choice.chooseOffer(0);
        choice.buy();
        assertEquals(ENCHANTER + 1, sent.getLast().npc);
    }

    @Test
    void anItemWithNothingLeftCanBeLookedAt() {
        var item = server.get(0).orElseThrow();
        while (!item.offers().list().isEmpty()) item = item.withEnchant(item.offers().list().getFirst());
        server.remove(0);
        server.store(item);
        report();
        choice.choose(0);
        assertEquals(0, choice.cell());
        assertEquals(List.of(), choice.offers());
        choice.chooseOffer(0);
        assertFalse(choice.canAsk());
    }
}
