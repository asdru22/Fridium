package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.stats.Loadout;

import java.util.ArrayList;

/**
 * A player's items: a bag of {@link #ROWS} by {@link #COLUMNS} cells holding anything, then one cell per
 * {@link EquipSlot}. Every cell has an index: the bag's come first, row by row, then the slots in
 * {@link EquipSlot} order ({@link #slotCell}). Like {@link io.github.asdru22.fridium.components.ability.SkillsComponent}
 * it belongs to the player, not to one hero: each new hero is built from this same instance's {@link #loadout}, so
 * items survive death. What a new player starts with is {@code server/HeroStart}'s. Clients keep a mirror that only shows what the server last reported ({@link #sync}).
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
     * Whether a hero at {@code level} may wear what swapping cells {@code from} and {@code to} would put in a slot:
     * the item's level is reached and the slot is {@link EquipSlot#open open}. A swap moves both ways, so both items
     * are checked. Says nothing about whether they fit ({@link #canMove}).
     */
    public boolean levelAllows(int from, int to, int level) {
        return wearable(get(from), to, level) && wearable(get(to), from, level);
    }

    private static boolean wearable(ItemInstance item, int cell, int level) {
        var slot = slotOf(cell);
        return item == null || slot == null || item.def().level() <= level && slot.open(level);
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
     * Empties cell {@code index} and returns what was in it, or null if it was empty or out of range. On a worn item it
     * counts from the next {@link #loadout}.
     */
    public ItemInstance remove(int index) {
        var item = get(index);
        if (item != null) cells[index] = null;
        return item;
    }

    /**
     * Whether {@code item} may sit in cell {@code index}: anything goes in the bag, a slot takes only a type of item
     * that fits it, and only one the hero may use.
     */
    public boolean fits(int index, ItemInstance item) {
        var slot = slotOf(index);
        if (item == null || slot == null) return true;
        var type = item.def().type();
        return type.fits(slot) && Heroes.of(hero).canUse(type);
    }

    /**
     * Whether the item in {@code from} can swap places with whatever is in {@code to}. Besides {@link #fits}, the same
     * item (by its def) is never worn in two slots at once, such as one artefact in both artefact slots.
     */
    public boolean canMove(int from, int to) {
        if (from == to || from < 0 || to < 0 || from >= CELLS || to >= CELLS || cells[from] == null) return false;
        return fits(to, cells[from]) && fits(from, cells[to])
            && !wornElsewhere(cells[from], to, from) && !wornElsewhere(cells[to], from, to);
    }

    /**
     * Whether putting {@code item} in cell {@code into} would wear its def twice: another slot than {@code into} and
     * {@code leaving} (the cell the swap empties) already holds it.
     */
    private boolean wornElsewhere(ItemInstance item, int into, int leaving) {
        if (item == null || slotOf(into) == null) return false;
        for (var slot : EquipSlot.values()) {
            int cell = slotCell(slot);
            if (cell != into && cell != leaving && cells[cell] != null && cells[cell].def() == item.def()) return true;
        }
        return false;
    }

    /**
     * The slot cell a hero at {@code level} would wear the item in cell {@code from} in when it asks for no slot,
     * such as a right click in the bag: the first open slot its type fits that is empty, else the first it could swap
     * into; -1 if none would take it.
     */
    public int wearCell(int from, int level) {
        var item = get(from);
        if (item == null) return -1;
        int swap = -1;
        for (var slot : item.def().type().slots) {
            int cell = slotCell(slot);
            if (!canMove(from, cell) || !levelAllows(from, cell, level)) continue;
            if (cells[cell] == null) return cell;
            if (swap < 0) swap = cell;
        }
        return swap;
    }

    /**
     * Swaps cells {@code from} and {@code to}. Returns false and changes nothing if {@link #canMove} says no. The
     * wearer's stats and perks follow only through a new {@link #loadout}.
     */
    public boolean move(int from, int to) {
        if (!canMove(from, to)) return false;
        var item = cells[from];
        cells[from] = cells[to];
        cells[to] = item;
        return true;
    }

    /**
     * Applies {@code enchant} to the item in cell {@code index}, bag or slot alike, as
     * {@link ItemInstance#withEnchant} does. Returns false and changes nothing for an empty cell or an item that cannot
     * take it ({@link ItemInstance#canEnchant}). On a worn item it counts from the next {@link #loadout}.
     */
    public boolean enchant(int index, Enchant enchant) {
        var item = get(index);
        if (item == null || !item.canEnchant(enchant.def())) return false;
        cells[index] = item.withEnchant(enchant);
        return true;
    }

    /**
     * What the worn items give their wearer. Bag items count for nothing.
     */
    public Loadout loadout() {
        return loadoutWithout(-1);
    }

    /**
     * {@link #loadout} as if cell {@code lifted} were empty: what the client shows while the player holds that item.
     * A bag cell or -1 leaves nothing out.
     */
    public Loadout loadoutWithout(int lifted) {
        var worn = new ArrayList<ItemInstance>();
        for (var slot : EquipSlot.values()) {
            var item = equipped(slot);
            if (item != null && slotCell(slot) != lifted) worn.add(item);
        }
        return Loadout.of(worn);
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
