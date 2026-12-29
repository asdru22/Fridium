package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.content.items.TestItems;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.progression.LevelRewards;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(TestItems.class)
class HeldItemTest {
    private static final int SWORD = 0, HELMET = 1, EMPTY = 7;
    private static final int WEAPON_SLOT = InventoryComponent.slotCell(EquipSlot.WEAPON);
    private static final int HELMET_SLOT = InventoryComponent.slotCell(EquipSlot.HELMET);

    private final InventoryComponent inventory = new InventoryComponent(HeroClass.PALADIN);
    private int level = 30;
    private final HeldItem held = new HeldItem(inventory, () -> level);

    @BeforeEach
    void fillTheBag() {
        inventory.store(ItemInstance.plain(TestItems.SWORD));
        inventory.store(ItemInstance.plain(TestItems.HELMET));
    }

    @Test
    void aClickOnAnEmptyCellHoldsNothing() {
        assertEquals(Optional.empty(), held.click(EMPTY));
        assertEquals(-1, held.cell());
        assertEquals(Optional.empty(), held.item());
    }

    @Test
    void theSecondClickAsksForTheMove() {
        assertEquals(Optional.empty(), held.click(SWORD));
        assertEquals(SWORD, held.cell());
        assertSame(TestItems.SWORD, held.item().orElseThrow().def());
        assertEquals(Optional.of(new HeldItem.Move(SWORD, EMPTY)), held.click(EMPTY));
        assertEquals(-1, held.cell());
        // Only the server moves it.
        assertFalse(inventory.isEmpty(SWORD));
    }

    @Test
    void aClickOnItsOwnCellPutsItBackWithoutAMove() {
        held.click(SWORD);
        assertEquals(Optional.empty(), held.click(SWORD));
        assertEquals(-1, held.cell());
    }

    @Test
    void itStaysHeldWhereItMayNotGo() {
        held.click(SWORD);
        assertEquals(Optional.empty(), held.click(HELMET_SLOT));
        assertEquals(SWORD, held.cell());
    }

    @Test
    void onlySlotsItCannotGoInAreBarred() {
        assertFalse(held.barredFrom(HELMET_SLOT), "nothing is held");
        held.click(SWORD);
        assertTrue(held.barredFrom(HELMET_SLOT));
        assertFalse(held.barredFrom(WEAPON_SLOT));
        assertFalse(held.barredFrom(HELMET), "a bag cell never is");
    }

    @Test
    void theHerosLevelBarsASlotThatOpensLater() {
        int amulet = inventory.firstFree(), slot = InventoryComponent.slotCell(EquipSlot.ARTEFACT_2);
        inventory.store(ItemInstance.plain(TestItems.AMULET, 9));
        level = LevelRewards.levelOf(EquipSlot.ARTEFACT_2.unlock) - 1;
        held.click(amulet);
        assertTrue(held.barredFrom(slot));
        assertEquals(Optional.empty(), held.click(slot));
        level++;
        assertFalse(held.barredFrom(slot));
        assertEquals(Optional.of(new HeldItem.Move(amulet, slot)), held.click(slot));
    }

    @Test
    void anItemTheServerTookAwayIsNoLongerHeld() {
        held.click(SWORD);
        inventory.remove(SWORD);
        assertEquals(-1, held.cell());
        assertFalse(held.drop());
    }

    @Test
    void droppingSaysWhetherThereWasSomething() {
        assertFalse(held.drop());
        held.click(SWORD);
        assertTrue(held.drop());
        assertEquals(-1, held.cell());
    }
}
