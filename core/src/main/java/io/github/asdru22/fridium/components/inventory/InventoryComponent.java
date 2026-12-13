package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.combat.Weapon;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.Item;
import io.github.asdru22.fridium.items.Items;
import io.github.asdru22.fridium.net.HeroClass;

/**
 * A player's items: a bag of {@link #ROWS} by {@link #COLUMNS} cells holding anything, then one cell per
 * {@link EquipSlot}. Every cell has an index: the bag's come first, row by row, then the slots in
 * {@link EquipSlot} order ({@link #slotCell}). Like {@link io.github.asdru22.fridium.components.ability.SkillsComponent}
 * it belongs to the player, not to one hero: each new hero gets this same instance and {@link #apply applies} it, so
 * items survive death. Clients keep a mirror that only shows what the server last reported ({@link #sync}).
 */
public final class InventoryComponent implements Component {
    public static final int COLUMNS = 10, ROWS = 4;
    public static final int BAG = COLUMNS * ROWS;
    public static final int CELLS = BAG + EquipSlot.values().length;

    private final HeroClass hero;
    private final Item[] cells = new Item[CELLS];

    public InventoryComponent(HeroClass hero) {
        this.hero = hero;
    }

    /**
     * An inventory holding {@code hero}'s starting items: {@link HeroClass#equipped} worn, {@link HeroClass#bag} in the
     * bag.
     *
     * @throws IllegalStateException if a worn item does not fit its slot
     */
    public static InventoryComponent starter(HeroClass hero) {
        var inventory = new InventoryComponent(hero);
        for (var id : hero.equipped) {
            var item = Items.get(id);
            int slot = slotCell(item.type().slot);
            if (inventory.cells[slot] != null || !inventory.fits(slot, item))
                throw new IllegalStateException(hero + " cannot start wearing " + id);
            inventory.cells[slot] = item;
        }
        for (var id : hero.bag) {
            if (!inventory.store(Items.get(id))) throw new IllegalStateException(hero + "'s starting bag is too full");
        }
        return inventory;
    }

    public static int slotCell(EquipSlot slot) {
        return BAG + slot.ordinal();
    }

    /**
     * The slot of cell {@code index}, or null for a bag cell.
     */
    public static EquipSlot slotOf(int index) {
        return index >= BAG && index < CELLS ? EquipSlot.values()[index - BAG] : null;
    }

    public HeroClass hero() {
        return hero;
    }

    /**
     * The item in cell {@code index}, or null if it is empty or out of range.
     */
    public Item get(int index) {
        return index >= 0 && index < CELLS ? cells[index] : null;
    }

    public Item equipped(EquipSlot slot) {
        return cells[slotCell(slot)];
    }

    /**
     * The equipped weapon if it shapes attacks, or null: a hero without one cannot melee.
     */
    public Weapon weapon() {
        return equipped(EquipSlot.WEAPON) instanceof Weapon w ? w : null;
    }

    /**
     * First empty bag cell, or -1 when the bag is full.
     */
    public int firstFree() {
        for (int i = 0; i < BAG; i++) if (cells[i] == null) return i;
        return -1;
    }

    /**
     * Puts {@code item} in the first free bag cell; false if the bag is full.
     */
    public boolean store(Item item) {
        int free = firstFree();
        if (free < 0) return false;
        cells[free] = item;
        return true;
    }

    /**
     * Whether {@code item} may sit in cell {@code index}: anything goes in the bag, a slot takes only its own type of
     * item, and only one the hero may use.
     */
    public boolean fits(int index, Item item) {
        var slot = slotOf(index);
        return item == null || slot == null || (item.type().slot == slot && hero.canUse(item.type()));
    }

    /**
     * Whether the item in {@code from} can swap places with whatever is in {@code to}.
     */
    public boolean canMove(int from, int to) {
        if (from == to || from < 0 || to < 0 || from >= CELLS || to >= CELLS || cells[from] == null) return false;
        return fits(to, cells[from]) && fits(from, cells[to]);
    }

    /**
     * Swaps cells {@code from} and {@code to}, moving the stats of whatever leaves or enters a slot on {@code stats}.
     * Returns false and changes nothing if {@link #canMove} says no.
     */
    public boolean move(int from, int to, StatsComponent stats) {
        if (!canMove(from, to)) return false;
        unequipAt(from, stats);
        unequipAt(to, stats);
        var item = cells[from];
        cells[from] = cells[to];
        cells[to] = item;
        equipAt(from, stats);
        equipAt(to, stats);
        return true;
    }

    private void unequipAt(int index, StatsComponent stats) {
        if (slotOf(index) != null && cells[index] != null) stats.unequip(cells[index]);
    }

    private void equipAt(int index, StatsComponent stats) {
        if (slotOf(index) != null && cells[index] != null) stats.equip(cells[index]);
    }

    /**
     * Gives a new hero the stats of every equipped item. Call before its health and mana are made, so items that raise
     * {@link io.github.asdru22.fridium.stats.Stat#MAX_HEALTH} count.
     */
    public void apply(StatsComponent stats) {
        for (var slot : EquipSlot.values()) {
            var item = equipped(slot);
            if (item != null) stats.equip(item);
        }
    }

    /**
     * Item ids of every cell, null for empty ones, for {@link io.github.asdru22.fridium.net.Protocol.InventoryState}.
     */
    public String[] ids() {
        var ids = new String[CELLS];
        for (int i = 0; i < CELLS; i++) ids[i] = cells[i] == null ? null : cells[i].id();
        return ids;
    }

    /**
     * Client side: replaces every cell with what the server last reported. Stats are the server's to apply.
     */
    public void sync(String[] ids) {
        for (int i = 0; i < CELLS; i++) cells[i] = i < ids.length ? Items.get(ids[i]) : null;
    }
}
