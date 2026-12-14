package io.github.asdru22.fridium.content.items;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every item in the game, by {@link ItemDef#id}, for what arrives over the network. The items themselves are constants in
 * their group: {@link WarriorWeapons}, {@link ArcherWeapons}, {@link Helmets}, {@link Chestplates}, {@link Boots} and
 * {@link Artefacts}. Add a new item to its group, then list it here to make it known to both server and clients; the
 * order here is the order of {@link #all}, so of the starting inventory.
 */
public final class Items {
    private static final Map<String, ItemDef> BY_ID = new LinkedHashMap<>();

    static {
        // Items register themselves in ItemDef.of; this only makes sure every group class has been initialized.
        for (var group : List.of(WarriorWeapons.class, ArcherWeapons.class, Helmets.class, Chestplates.class, Boots.class,
            Artefacts.class)) {
            try {
                Class.forName(group.getName());
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private Items() {
    }

    /**
     * Called by {@link ItemDef#of}; the order of registration is the order of {@link #all}.
     */
    static void register(ItemDef itemDef) {
        if (BY_ID.put(itemDef.id(), itemDef) != null) throw new IllegalStateException("Duplicate item id " + itemDef.id());
    }

    /**
     * Swaps the item registered under the same id for {@code itemDef}, keeping its place in the order; used by
     * {@link ItemDef#withShape}, which makes a changed copy of an item that {@link ItemDef#of} already registered.
     */
    static void replace(ItemDef itemDef) {
        if (BY_ID.replace(itemDef.id(), itemDef) == null) throw new IllegalStateException("Unregistered item " + itemDef.id());
    }

    /**
     * The item with {@code id}, for the network and saved data, where an id is all there is; code names items by the
     * constants of their group. Null for null.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static ItemDef get(String id) {
        if (id == null) return null;
        var item = BY_ID.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item " + id);
        return item;
    }

    public static Collection<ItemDef> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
