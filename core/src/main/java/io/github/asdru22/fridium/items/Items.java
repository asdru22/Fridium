package io.github.asdru22.fridium.items;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every item in the game, by {@link Item#id}. Add a new item here to make it known to both server and clients.
 */
public final class Items {
    private static final Map<String, Item> BY_ID = new LinkedHashMap<>();

    static {
        register(new DullSword());
        register(new Spear());
        register(new Bow());
        register(new Helmet());
        register(new Chestplate());
        register(new Boots());
        register(new Amulet());
    }

    private Items() {
    }

    private static void register(Item item) {
        if (BY_ID.put(item.id(), item) != null) throw new IllegalStateException("Duplicate item id " + item.id());
    }

    /**
     * The item with {@code id}, or null for null.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static Item get(String id) {
        if (id == null) return null;
        var item = BY_ID.get(id);
        if (item == null) throw new IllegalArgumentException("Unknown item " + id);
        return item;
    }

    public static Collection<Item> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }
}
