package io.github.asdru22.fridium.content.items;

import io.github.asdru22.fridium.content.Registry;

import java.util.Comparator;
import java.util.List;

/**
 * Every item in the game, by {@link ItemDef#id}, for what arrives over the network. The items themselves are constants in
 * their group: {@link PaladinWeapons}, {@link ArcherWeapons}, {@link MageWeapons}, {@link RougeWeapons}, {@link Helmets}, {@link Chestplates}, {@link Boots} and
 * {@link Artefacts}. Add a new item to its group; it registers itself in {@link ItemDef#of}, and a new group is listed
 * in {@link #REGISTRY}.
 */
public final class Items {
    /**
     * Items register as their group class is initialized, which may be before this one, during it or on the first
     * lookup; every group class is listed here so a lookup sees them all.
     */
    static final Registry<String, ItemDef> REGISTRY = new Registry<>("item", ItemDef::id)
        .loadedFrom(PaladinWeapons.class, ArcherWeapons.class, MageWeapons.class, RougeWeapons.class, Helmets.class, Chestplates.class, Boots.class,
            Artefacts.class);

    private Items() {
    }

    /**
     * The item with {@code id}, for the network and saved data, where an id is all there is; code names items by the
     * constants of their group. Null for null.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static ItemDef get(String id) {
        if (id == null) return null;
        return REGISTRY.get(id);
    }

    /**
     * Every item, in {@link io.github.asdru22.fridium.items.ItemType} order and by id within a type, so the starting
     * inventory is the same whichever group class the game happened to touch first. Registration order is not used:
     * it follows class initialization.
     */
    public static List<ItemDef> all() {
        return REGISTRY.all().stream()
            .sorted(Comparator.comparing(ItemDef::type).thenComparing(ItemDef::id))
            .toList();
    }
}
