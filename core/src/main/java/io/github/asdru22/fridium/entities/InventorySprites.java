package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import io.github.asdru22.fridium.content.items.ItemDef;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.net.HeroClass;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Client side: what the inventory screen draws, from {@code inventory/} in the {@link SpriteAtlas}, each {@link #SIZE}
 * pixels square. Each equipment slot shows a silhouette while empty, {@link EquipSlot#empty}; the weapon slot's is
 * {@link HeroClass#emptySlot}, since each hero has its own weapon ({@code weapon_assassin} waits for a hero not in the
 * game yet). An item's icon is {@link ItemDef#sprite}. A slot, hero or item without a sprite file shows the atlas'
 * {@code missing}. Kept apart from {@link ItemDef} and {@link EquipSlot}, which the server uses too and so
 * must not hold textures.
 */
public final class InventorySprites {
    /**
     * Sprite size in pixels.
     */
    public static final int SIZE = 11;

    /**
     * Empty-slot silhouettes each hero sees: the shared ones plus its own weapon's.
     */
    private final Map<HeroClass, Map<EquipSlot, AtlasRegion>> slots = new EnumMap<>(HeroClass.class);
    private final Map<ItemDef, AtlasRegion> items = new HashMap<>();
    private final AtlasRegion missing;

    public InventorySprites(SpriteAtlas atlas) {
        missing = atlas.missing();
        for (var hero : HeroClass.values()) {
            var heroSlots = new EnumMap<EquipSlot, AtlasRegion>(EquipSlot.class);
            for (var slot : EquipSlot.values()) heroSlots.put(slot, atlas.region(hero.emptySlot(slot)));
            slots.put(hero, heroSlots);
        }
        for (var item : Items.all()) items.put(item, atlas.region(item.sprite()));
    }

    /**
     * What a chest looks like in the world: the missing texture until someone draws {@code sprites/props/chest}.
     */
    public AtlasRegion chest() {
        return missing;
    }

    /**
     * The icon of {@code item}, or the missing texture if it has none.
     */
    public AtlasRegion item(ItemDef itemDef) {
        return items.getOrDefault(itemDef, missing);
    }

    /**
     * The silhouette {@code hero} sees in its empty {@code slot}, or the missing texture if there is none.
     */
    public AtlasRegion emptySlot(EquipSlot slot, HeroClass hero) {
        return slots.get(hero).getOrDefault(slot, missing);
    }
}
