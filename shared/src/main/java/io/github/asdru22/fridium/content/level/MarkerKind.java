package io.github.asdru22.fridium.content.level;

import io.github.asdru22.fridium.content.items.PaladinWeapons;

/**
 * What a {@link Marker} on a level's tile stands for: what appears there but is no prop, as those are
 * {@link PlacedProp placed} themselves. The creative mode places them; the server reads them when the level starts.
 */
public enum MarkerKind {
    /**
     * Where heroes appear, in join order; later ones reuse them.
     */
    HERO("hero", Ref.NONE, null),
    /**
     * Where a mob appears, picked from the {@link SpawnPool} the marker names.
     */
    MOB("mob", Ref.POOL, null),
    /**
     * Where the item the marker names lies.
     */
    ITEM("item", Ref.ITEM, PaladinWeapons.DULL_SWORD.id());

    /**
     * Name in saved maps.
     */
    public final String id;
    /**
     * What a marker of this kind names in its {@link Marker#ref}.
     */
    public final Ref ref;
    /**
     * What a marker of this kind names when it says nothing, as maps made before its kind named anything do; null for
     * a kind that must say.
     */
    public final String fallback;

    MarkerKind(String id, Ref ref, String fallback) {
        this.id = id;
        this.ref = ref;
        this.fallback = fallback;
    }

    /**
     * The kind a saved map calls {@code id}.
     *
     * @throws IllegalArgumentException for an unknown id
     */
    public static MarkerKind byId(String id) {
        for (var kind : values()) if (kind.id.equals(id)) return kind;
        throw new IllegalArgumentException("Unknown marker " + id);
    }
}
