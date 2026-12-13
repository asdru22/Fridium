package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemType;
import io.github.asdru22.fridium.net.HeroClass;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: what the inventory screen draws from row {@link #ROW} of the {@link SpriteSheet}. Each equipment slot shows
 * a silhouette while empty; the weapon slot's depends on the hero, since each hero has its own weapon. Items without an
 * icon of their own show {@link #MISSING_COLUMN}'s missing-texture cell. Kept apart from {@link ItemType} and
 * {@link EquipSlot}, which the server uses too and so must not hold textures.
 */
public final class InventorySprites {
    /**
     * Sheet row holding the inventory sprites.
     */
    private static final int ROW = 4;
    /**
     * Sheet column of each empty equipment slot's silhouette, except the weapon slot: see {@link #WEAPON_COLUMN}.
     */
    private static final Map<EquipSlot, Integer> SLOT_COLUMN = new EnumMap<>(Map.of(
        EquipSlot.BOOTS, 3,
        EquipSlot.CHESTPLATE, 4,
        EquipSlot.HELMET, 5,
        EquipSlot.AMULET, 6
    ));
    /**
     * Sheet column of the empty weapon slot's silhouette, by hero: sword at 0, bow at 1. Column 2 holds knives for the
     * assassin, not in the game yet.
     */
    private static final Map<HeroClass, Integer> WEAPON_COLUMN = new EnumMap<>(Map.of(
        HeroClass.WARRIOR, 0,
        HeroClass.ARCHER, 1
    ));
    /**
     * Sheet column of each item's icon. None has one yet: they all show the missing texture.
     */
    private static final Map<ItemType, Integer> ITEM_COLUMN = new EnumMap<>(ItemType.class);
    /**
     * Sheet column of the missing-texture cell.
     */
    private static final int MISSING_COLUMN = 7;
    /**
     * Sprite size in pixels: a cell without its top pixel row, which the outline border leaves empty, so it fills a
     * square inventory cell.
     */
    public static final int SIZE = SpriteSheet.CELL_W;

    /**
     * Empty-slot silhouettes each hero sees: the shared ones plus its own weapon's.
     */
    private final Map<HeroClass, Map<EquipSlot, TextureRegion>> slots = new EnumMap<>(HeroClass.class);
    private final Map<ItemType, TextureRegion> items = new EnumMap<>(ItemType.class);
    private final TextureRegion missing;

    public InventorySprites(SpriteSheet sheet) {
        for (var hero : HeroClass.values()) {
            var heroSlots = new EnumMap<EquipSlot, TextureRegion>(EquipSlot.class);
            SLOT_COLUMN.forEach((slot, column) -> heroSlots.put(slot, square(sheet, column)));
            var weapon = WEAPON_COLUMN.get(hero);
            if (weapon != null) heroSlots.put(EquipSlot.WEAPON, square(sheet, weapon));
            slots.put(hero, heroSlots);
        }
        ITEM_COLUMN.forEach((type, column) -> items.put(type, square(sheet, column)));
        missing = square(sheet, MISSING_COLUMN);
    }

    private static TextureRegion square(SpriteSheet sheet, int column) {
        return new TextureRegion(sheet.cell(column, ROW), 0, SpriteSheet.CELL_H - SIZE, SIZE, SIZE);
    }

    /**
     * The icon of {@code type}, or the missing texture if it has none.
     */
    public TextureRegion item(ItemType type) {
        return items.getOrDefault(type, missing);
    }

    /**
     * The silhouette {@code hero} sees in its empty {@code slot}, or the missing texture if there is none.
     */
    public TextureRegion emptySlot(EquipSlot slot, HeroClass hero) {
        return slots.get(hero).getOrDefault(slot, missing);
    }
}
