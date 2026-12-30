package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The client's side of the blacksmith, against an inventory changed as the server would.
 */
@ExtendWith(TestItems.class)
class RaiseChoiceTest {
    private static final int BLACKSMITH = 7, DEPTH = 5, NONE = RaiseChoice.NONE;
    private static final int WEAPON = InventoryComponent.slotCell(EquipSlot.WEAPON);
    private final InventoryComponent server = new InventoryComponent(HeroClass.PALADIN);
    private final InventoryComponent mirror = new InventoryComponent(HeroClass.PALADIN);
    private final List<Protocol.RaiseItem> sent = new ArrayList<>();
    private final RaiseChoice choice = new RaiseChoice(mirror, sent::add);

    /**
     * In the bag a helmet, a chestplate already of the depth and two boots just alike; a sword worn.
     */
    @BeforeEach
    void open() {
        server.store(ItemInstance.plain(TestItems.SWORD, 2));
        server.move(0, WEAPON);
        server.store(ItemInstance.plain(TestItems.HELMET, 3).seen(1));
        server.store(ItemInstance.plain(TestItems.CHESTPLATE, DEPTH));
        server.store(ItemInstance.plain(TestItems.BOOTS, 1));
        server.store(ItemInstance.plain(TestItems.BOOTS, 1));
        report();
        var state = new Protocol.SmithState();
        state.depth = DEPTH;
        choice.sync(state);
        choice.visit(BLACKSMITH);
    }

    private void report() {
        mirror.sync(server.data());
        choice.inventoryChanged();
    }

    @Test
    void itListsWhatIsBelowTheDepthWornFirstWithLevelsAndPrices() {
        var entries = choice.entries();
        assertEquals(List.of(WEAPON, 0, 2, 3), entries.stream().map(RaiseChoice.Entry::cell).toList());
        assertEquals(List.of(true, false, false, false), entries.stream().map(RaiseChoice.Entry::worn).toList());
        assertEquals(List.of(2, 3, 1, 1), entries.stream().map(e -> e.item().level()).toList());
        assertEquals(List.of(49 + 49 + 56, 49 + 56, 42 + 49 + 49 + 56, 42 + 49 + 49 + 56),
            entries.stream().map(RaiseChoice.Entry::price).toList());
        assertTrue(entries.stream().allMatch(e -> e.to() == DEPTH));
    }

    @Test
    void withNoDepthNothingIsListed() {
        choice.sync(new Protocol.SmithState());
        assertEquals(List.of(), choice.entries());
        choice.choose(0);
        assertEquals(NONE, choice.cell());
    }

    @Test
    void theRequestNamesTheItemAsItWasSeen() {
        choice.raise();
        choice.choose(0);
        choice.raise();
        choice.raise();
        assertEquals(1, sent.size(), "a double click asks once");
        var asked = sent.getFirst();
        assertEquals(BLACKSMITH, asked.npc);
        assertEquals(0, asked.cell);
        assertEquals(DEPTH, asked.to);
        assertEquals(server.get(0).orElseThrow().stamp(), asked.seen);
        choice.choose(2);
        assertEquals(0, choice.cell(), "not while a request is on its way");
    }

    @Test
    void whatCannotBeRaisedCannotBeChosen() {
        for (int cell : new int[]{1, 4, -1, InventoryComponent.CELLS}) {
            choice.choose(cell);
            assertEquals(NONE, choice.cell(), "cell " + cell);
        }
        assertFalse(choice.canAsk());
    }

    @Test
    void onceRaisedNothingIsChosenAndTheItemIsOffTheList() {
        choice.choose(0);
        choice.raise();
        server.raise(0, DEPTH);
        report();
        assertEquals(NONE, choice.cell());
        assertTrue(choice.entry().isEmpty());
        assertEquals(List.of(WEAPON, 2, 3), choice.entries().stream().map(RaiseChoice.Entry::cell).toList());
        choice.choose(2);
        assertTrue(choice.canAsk());
    }

    @Test
    void aRefusalAllowsAnotherTry() {
        choice.choose(0);
        choice.raise();
        choice.refused();
        assertTrue(choice.canAsk());
        assertEquals(0, choice.cell());
    }

    @Test
    void theChoiceFollowsAnItemThatMovesAndNeverFallsOnWhatTookItsPlace() {
        choice.choose(0);
        choice.raise();
        server.move(0, 2);
        report();
        assertEquals(2, choice.cell());
        assertTrue(choice.canAsk(), "the request named the cell it left");
        server.remove(2);
        server.store(ItemInstance.plain(TestItems.HELMET, 2));
        report();
        assertEquals(NONE, choice.cell());
    }

    @Test
    void ofTwoJustAlikeTheChoiceNeverJumpsToTheOther() {
        choice.choose(2);
        server.remove(2);
        report();
        assertEquals(NONE, choice.cell(), "sold");
        choice.choose(3);
        server.move(3, 9);
        report();
        assertEquals(9, choice.cell(), "alone by now");
    }

    @Test
    void anotherVisitStartsAfresh() {
        choice.choose(0);
        choice.raise();
        choice.visit(Protocol.NpcVisit.NONE);
        choice.visit(BLACKSMITH + 1);
        assertEquals(NONE, choice.cell());
        choice.choose(0);
        choice.raise();
        assertEquals(BLACKSMITH + 1, sent.getLast().npc);
    }
}
