package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.Item;
import io.github.asdru22.fridium.items.Items;
import io.github.asdru22.fridium.net.HeroClass;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Client side: what the inventory screen draws, from {@code inventory/} in the {@link SpriteAtlas}, each {@link #SIZE}
 * pixels square. Each equipment slot shows a silhouette while empty, {@code slot_<slot>}; the weapon slot's is
 * {@code weapon_<hero>}, since each hero has its own weapon ({@code weapon_assassin} waits for a hero not in the game
 * yet). An item's icon is {@code items/<id>}. Names are the constants' in lower case; a slot, hero or item without a
 * sprite shows the atlas' {@code missing}. Kept apart from {@link Item} and {@link EquipSlot}, which the server uses too and so
 * must not hold textures.
 */
public final class InventorySprites {
    /**
     * Sprite size in pixels.
     */
    public static final int SIZE = 11;
    private static final String FOLDER = "inventory/", ITEM_FOLDER = "items/";

    /**
     * Empty-slot silhouettes each hero sees: the shared ones plus its own weapon's.
     */
    private final Map<HeroClass, Map<EquipSlot, TextureRegion>> slots = new EnumMap<>(HeroClass.class);
    private final Map<String, TextureRegion> items = new HashMap<>();
    private final TextureRegion missing;

    public InventorySprites(SpriteAtlas atlas) {
        missing = atlas.missing();
        for (var hero : HeroClass.values()) {
            var heroSlots = new EnumMap<EquipSlot, TextureRegion>(EquipSlot.class);
            for (var slot : EquipSlot.values())
                heroSlots.put(slot, slot == EquipSlot.WEAPON ? sprite(atlas, "weapon_", hero) : sprite(atlas, "slot_", slot));
            slots.put(hero, heroSlots);
        }
        for (var item : Items.all()) items.put(item.id(), atlas.region(ITEM_FOLDER + item.id()));
    }

    private TextureRegion sprite(SpriteAtlas atlas, String prefix, Enum<?> constant) {
        return atlas.region(FOLDER + prefix + constant.name().toLowerCase(Locale.ROOT));
    }

    /**
     * The icon of {@code item}, or the missing texture if it has none.
     */
    public TextureRegion item(Item item) {
        return items.getOrDefault(item.id(), missing);
    }

    /**
     * The silhouette {@code hero} sees in its empty {@code slot}, or the missing texture if there is none.
     */
    public TextureRegion emptySlot(EquipSlot slot, HeroClass hero) {
        return slots.get(hero).getOrDefault(slot, missing);
    }
}
