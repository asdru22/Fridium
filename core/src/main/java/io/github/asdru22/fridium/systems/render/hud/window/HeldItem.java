package io.github.asdru22.fridium.systems.render.hud.window;

import io.github.asdru22.fridium.components.inventory.InventoryComponent;
import io.github.asdru22.fridium.items.ItemInstance;

import java.util.Optional;
import java.util.function.IntSupplier;

/**
 * Client side: the item picked up in the inventory and where it may go. It stays in its cell until the server moves it:
 * this only says what a click means. No libGDX.
 */
final class HeldItem {
    /**
     * A move to ask the server for, from one cell to another.
     */
    record Move(int from, int to) {
    }

    private final InventoryComponent inventory;
    private final IntSupplier level;
    /**
     * Cell of the item picked up, or -1.
     */
    private int cell = -1;

    /**
     * Holds items of {@code inventory}, whose hero is at {@code level}.
     */
    HeldItem(InventoryComponent inventory, IntSupplier level) {
        this.inventory = inventory;
        this.level = level;
    }

    /**
     * Cell of the item held, or -1. An item gone from its cell, as after a respawn, is no longer held.
     */
    int cell() {
        if (inventory.isEmpty(cell)) cell = -1;
        return cell;
    }

    Optional<ItemInstance> item() {
        return inventory.get(cell());
    }

    /**
     * Lets go of the item, if there is one, and returns whether there was.
     */
    boolean drop() {
        boolean held = cell() >= 0;
        cell = -1;
        return held;
    }

    /**
     * A click on cell {@code index}: picks up what is there, puts the held item back in its own cell, or lets go of it
     * with the move that takes it to {@code index}. Where it may not go it stays held.
     */
    Optional<Move> click(int index) {
        int from = cell();
        if (from < 0) {
            if (!inventory.isEmpty(index)) cell = index;
            return Optional.empty();
        }
        if (index != from && !canMove(from, index)) return Optional.empty();
        cell = -1;
        return index == from ? Optional.empty() : Optional.of(new Move(from, index));
    }

    /**
     * Whether cell {@code index} is an equip slot the held item may not go in.
     */
    boolean barredFrom(int index) {
        int from = cell();
        return from >= 0 && index != from && InventoryComponent.isSlot(index) && !canMove(from, index);
    }

    /**
     * Whether the server will accept this move: the items fit and the hero's level allows wearing them.
     */
    boolean canMove(int from, int to) {
        return inventory.canMove(from, to) && inventory.levelAllows(from, to, level.getAsInt());
    }
}
