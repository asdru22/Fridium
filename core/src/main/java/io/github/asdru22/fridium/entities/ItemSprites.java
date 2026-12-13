package io.github.asdru22.fridium.entities;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.items.ItemType;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side: the inventory icon of each {@link ItemType}, one cell of row {@link #ROW} of the {@link SpriteSheet}. A new
 * item is a new cell in that row plus an entry in {@link #COLUMN}. Kept apart from {@link ItemType}, which the server
 * uses too and so must not hold textures.
 */
public final class ItemSprites {
    /**
     * Sheet row holding the item icons.
     */
    private static final int ROW = 4;
    /**
     * Sheet column of each item's icon.
     */
    private static final Map<ItemType, Integer> COLUMN = new EnumMap<>(Map.of(
        ItemType.SWORD, 0,
        ItemType.BOW, 1,
        ItemType.SPEAR, 2,
        ItemType.BOOTS, 3,
        ItemType.CHESTPLATE, 4,
        ItemType.HELMET, 5,
        ItemType.AMULET, 6
    ));
    /**
     * Icon size in pixels: a cell without its top pixel row, which the outline border leaves empty, so it fills a
     * square inventory cell.
     */
    public static final int SIZE = SpriteSheet.CELL_W;

    private final Map<ItemType, TextureRegion> icons = new EnumMap<>(ItemType.class);

    public ItemSprites(SpriteSheet sheet) {
        COLUMN.forEach((type, column) -> icons.put(type,
            new TextureRegion(sheet.cell(column, ROW), 0, SpriteSheet.CELL_H - SIZE, SIZE, SIZE)));
    }

    /**
     * The icon of {@code type}.
     *
     * @throws IllegalArgumentException if no icon is mapped to that type
     */
    public TextureRegion icon(ItemType type) {
        var icon = icons.get(type);
        if (icon == null) throw new IllegalArgumentException("No item sprite for " + type);
        return icon;
    }
}
