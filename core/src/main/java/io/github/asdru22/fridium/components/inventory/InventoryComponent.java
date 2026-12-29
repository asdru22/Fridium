package io.github.asdru22.fridium.components.inventory;

import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;
import io.github.asdru22.fridium.progression.HeroClass;
import io.github.asdru22.fridium.stats.Loadout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Optional;
import java.util.function.ToLongBiFunction;
import java.util.stream.IntStream;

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
     * the slot is {@link EquipSlot#open open}; no item needs a level. A swap moves both ways, so both items
     * are checked. Says nothing about whether they fit ({@link #canMove}).
     */
    public boolean levelAllows(int from, int to, int level) {
        return wearable(from, to, level) && wearable(to, from, level);
    }

    /**
     * Whether whatever is in cell {@code from} may be worn in cell {@code cell} at {@code level}: an empty cell or a
     * bag cell always may.
     */
    private boolean wearable(int from, int cell, int level) {
        return isEmpty(from) || slotOf(cell).map(slot -> slot.open(level)).orElse(true);
    }

    public static int slotCell(EquipSlot slot) {
        return BAG + slot.ordinal();
    }

    /**
     * The slot of cell {@code index}; empty for a bag cell.
     */
    public static Optional<EquipSlot> slotOf(int index) {
        return isSlot(index) ? Optional.of(EquipSlot.values()[index - BAG]) : Optional.empty();
    }

    /**
     * Whether cell {@code index} is an equip slot rather than a bag cell.
     */
    public static boolean isSlot(int index) {
        return index >= BAG && index < CELLS;
    }

    public HeroClass hero() {
        return hero;
    }

    /**
     * The item in cell {@code index}; empty if the cell is empty or out of range.
     */
    public Optional<ItemInstance> get(int index) {
        return Optional.ofNullable(index >= 0 && index < CELLS ? cells[index] : null);
    }

    /**
     * Whether cell {@code index} holds nothing, or is out of range.
     */
    public boolean isEmpty(int index) {
        return get(index).isEmpty();
    }

    public Optional<ItemInstance> equipped(EquipSlot slot) {
        return get(slotCell(slot));
    }

    /**
     * What the equipped weapon is if it shapes attacks ({@link ItemDef#shape}); empty for a hero that cannot melee.
     */
    public Optional<ItemDef> meleeWeapon() {
        return equipped(EquipSlot.WEAPON).map(ItemInstance::def).filter(def -> def.shape() != null);
    }

    /**
     * What the equipped weapon is if it shoots ({@link ItemDef#projectile}); empty for a hero that cannot shoot.
     */
    public Optional<ItemDef> rangedWeapon() {
        return equipped(EquipSlot.WEAPON).map(ItemInstance::def).filter(def -> def.projectile() != null);
    }

    /**
     * First empty bag cell, or -1 when the bag is full.
     */
    public int firstFree() {
        for (int i = 0; i < BAG; i++) if (isEmpty(i)) return i;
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
     * Empties cell {@code index} and returns what was in it; empty if it was empty or out of range. On a worn item it
     * counts from the next {@link #loadout}.
     */
    public Optional<ItemInstance> remove(int index) {
        var item = get(index);
        item.ifPresent(i -> cells[index] = null);
        return item;
    }

    /**
     * Whether {@code item} may sit in cell {@code index}: anything goes in the bag, a slot takes only a type of item
     * that fits it, and only one the hero may use.
     */
    public boolean fits(int index, ItemInstance item) {
        var type = item.def().type();
        return slotOf(index).map(slot -> type.fits(slot) && Heroes.of(hero).canUse(type)).orElse(true);
    }

    /**
     * Whether the item in {@code from} can swap places with whatever is in {@code to}. Besides {@link #fits}, the same
     * item (by its def) is never worn in two slots at once, such as one artefact in both artefact slots.
     */
    public boolean canMove(int from, int to) {
        if (from == to || to < 0 || to >= CELLS || isEmpty(from)) return false;
        return fitsWithoutTwin(from, to) && fitsWithoutTwin(to, from);
    }

    /**
     * Whether whatever is in cell {@code from} may go to cell {@code into} in a swap: it {@link #fits} there and is
     * not {@link #wornElsewhere}. An empty cell always may.
     */
    private boolean fitsWithoutTwin(int from, int into) {
        return get(from).map(item -> fits(into, item) && !wornElsewhere(item, into, from)).orElse(true);
    }

    /**
     * Whether putting {@code item} in cell {@code into} would wear its def twice: another slot than {@code into} and
     * {@code leaving} (the cell the swap empties) already holds it.
     */
    private boolean wornElsewhere(ItemInstance item, int into, int leaving) {
        if (!isSlot(into)) return false;
        for (var slot : EquipSlot.values()) {
            int cell = slotCell(slot);
            if (cell != into && cell != leaving && get(cell).filter(worn -> worn.def() == item.def()).isPresent())
                return true;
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
        if (item.isEmpty()) return -1;
        int swap = -1;
        for (var slot : item.get().def().type().slots) {
            int cell = slotCell(slot);
            if (!canMove(from, cell) || !levelAllows(from, cell, level)) continue;
            if (isEmpty(cell)) return cell;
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
        var item = get(index).filter(i -> i.canEnchant(enchant.def()));
        item.ifPresent(i -> cells[index] = i.withEnchant(enchant));
        return item.isPresent();
    }

    /**
     * Raises the item in cell {@code index}, bag or slot alike, to level {@code to}, as {@link ItemInstance#raised} does.
     * Returns false and changes nothing for an empty cell or an item of that level or above. On a worn item it counts
     * from the next {@link #loadout}.
     */
    public boolean raise(int index, int to) {
        var item = get(index).filter(i -> i.level() < to);
        item.ifPresent(i -> cells[index] = i.raised(to));
        return item.isPresent();
    }

    /**
     * Gives every item no enchanter saw yet its offers ({@link ItemInstance#seen}), bag and slots alike, and returns
     * whether there was any. Those that had offers keep them.
     *
     * @param seeds the seed for an item's offers, by what it is and how many of the same got theirs just before it, those
     *              of the lowest level first: neither where items lie in the bag nor raising one makes other offers
     */
    public boolean showOffers(ToLongBiFunction<ItemDef, Integer> seeds) {
        var unseen = IntStream.range(0, CELLS).filter(i -> cells[i] != null && cells[i].offers() == null).boxed()
            .sorted(Comparator.comparingInt(i -> cells[i].level())).toList();
        var rolled = new HashMap<ItemDef, Integer>();
        for (int i : unseen) {
            int twins = rolled.merge(cells[i].def(), 1, Integer::sum) - 1;
            cells[i] = cells[i].seen(seeds.applyAsLong(cells[i].def(), twins));
        }
        return !unseen.isEmpty();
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
        for (var slot : EquipSlot.values())
            if (slotCell(slot) != lifted) equipped(slot).ifPresent(worn::add);
        return Loadout.of(worn);
    }

    /**
     * Every cell, null for empty ones, for {@link Protocol.InventoryState}.
     */
    public Protocol.ItemData[] data() {
        var data = new Protocol.ItemData[CELLS];
        for (int i = 0; i < CELLS; i++) data[i] = get(i).map(ItemInstance::toData).orElse(null);
        return data;
    }

    /**
     * Client side: replaces every cell with what the server last reported. Stats are the server's to apply.
     */
    public void sync(Protocol.ItemData[] data) {
        for (int i = 0; i < CELLS; i++) cells[i] = i < data.length ? ItemInstance.of(data[i]) : null;
    }
}
