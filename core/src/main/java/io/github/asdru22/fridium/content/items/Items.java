package io.github.asdru22.fridium.content.items;

import java.lang.invoke.MethodHandles;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Every item in the game, by {@link ItemDef#id}, for what arrives over the network. The items themselves are constants in
 * their group: {@link WarriorWeapons}, {@link ArcherWeapons}, {@link Helmets}, {@link Chestplates}, {@link Boots} and
 * {@link Artefacts}. Add a new item to its group; it registers itself in {@link ItemDef#of}, and a new group is listed
 * in {@link #GROUPS}.
 */
public final class Items {
    private static final Map<String, ItemDef> BY_ID = new HashMap<>();
    /**
     * Every class of item constants. Items register as their class is initialized, which may be before this one or
     * during it, so this only makes sure each has been.
     */
    private static final List<Class<?>> GROUPS = List.of(WarriorWeapons.class, ArcherWeapons.class, Helmets.class,
        Chestplates.class, Boots.class, Artefacts.class);

    static {
        var lookup = MethodHandles.lookup();
        for (var group : GROUPS) {
            try {
                lookup.ensureInitialized(group);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    private Items() {
    }

    /**
     * Called by {@link ItemDef#of} and {@link ItemDef#weapon}.
     */
    static void register(ItemDef item) {
        if (BY_ID.put(item.id(), item) != null) throw new IllegalStateException("Duplicate item id " + item.id());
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

    /**
     * Every item, in {@link io.github.asdru22.fridium.items.ItemType} order and by id within a type, so the starting
     * inventory is the same whichever group class the game happened to touch first. Registration order is not used:
     * it follows class initialization.
     */
    public static List<ItemDef> all() {
        return BY_ID.values().stream()
            .sorted(Comparator.comparing((ItemDef item) -> item.type()).thenComparing(ItemDef::id))
            .toList();
    }
}
