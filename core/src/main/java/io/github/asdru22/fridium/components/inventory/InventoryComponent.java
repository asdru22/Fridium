package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;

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
    private final ItemInstance[] cells = new ItemInstance[CELLS];

    public InventoryComponent(HeroClass hero) {
        this.hero = hero;
    }

    /**
     * An inventory holding every {@link Items item}, plain: the first one {@code hero} may use for each slot is worn (in
     * registration order), the rest go in the bag.
     *
     * @throws IllegalStateException if the bag is too small
     */
    public static InventoryComponent starter(HeroClass hero) {
        var inventory = new InventoryComponent(hero);
        for (var def : Items.all()) {
            var item = ItemInstance.plain(def);
            int slot = slotCell(def.type().slot);
            if (inventory.cells[slot] == null && inventory.fits(slot, item)) inventory.cells[slot] = item;
            else if (!inventory.store(item)) throw new IllegalStateException(hero + "'s starting bag is too full");
        }
        return inventory;
    }

    /**
     * An inventory holding only the first weapon {@code hero} may use, worn, in registration order: the basic kit,
     * with no armor and an empty bag.
     */
    public static InventoryComponent basic(HeroClass hero) {
        var inventory = new InventoryComponent(hero);
        int slot = slotCell(EquipSlot.WEAPON);
        for (var def : Items.all()) {
            var item = ItemInstance.plain(def);
            if (def.type().slot != EquipSlot.WEAPON || !inventory.fits(slot, item)) continue;
            inventory.cells[slot] = item;
            break;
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
    public ItemInstance get(int index) {
        return index >= 0 && index < CELLS ? cells[index] : null;
    }

    public ItemInstance equipped(EquipSlot slot) {
        return cells[slotCell(slot)];
    }

    /**
     * What the equipped weapon is if it shapes attacks, or null: a hero without one cannot melee.
     */
    public ItemDef weapon() {
        var item = equipped(EquipSlot.WEAPON);
        return item != null && item.def().shape() != null ? item.def() : null;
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
    public boolean store(ItemInstance item) {
        int free = firstFree();
        if (free < 0) return false;
        cells[free] = item;
        return true;
    }

    /**
     * Whether {@code item} may sit in cell {@code index}: anything goes in the bag, a slot takes only its own type of
     * item, and only one the hero may use.
     */
    public boolean fits(int index, ItemInstance item) {
        var slot = slotOf(index);
        if (item == null || slot == null) return true;
        var type = item.def().type();
        return type.slot == slot && hero.canUse(type);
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
     * Every cell, null for empty ones, for {@link Protocol.InventoryState}.
     */
    public Protocol.ItemData[] data() {
        var data = new Protocol.ItemData[CELLS];
        for (int i = 0; i < CELLS; i++) data[i] = cells[i] == null ? null : cells[i].toData();
        return data;
    }

    /**
     * Client side: replaces every cell with what the server last reported. Stats are the server's to apply.
     */
    public void sync(Protocol.ItemData[] data) {
        for (int i = 0; i < CELLS; i++) cells[i] = i < data.length ? ItemInstance.of(data[i]) : null;
    }
}
