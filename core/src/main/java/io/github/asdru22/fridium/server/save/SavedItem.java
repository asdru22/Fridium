package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.net.Protocol;

/**
 * One item as a save keeps it. A class of its own, so a change of the message {@link Protocol.ItemData} does not
 * change what saves hold. Ids only, plain fields for the JSON reader.
 */
public final class SavedItem {
    public String id;
    /**
     * Enchantment ids, and the level of each at the same index.
     */
    public String[] enchants;
    public int[] levels;
    /**
     * The slot it is worn in; null for one in the bag or on the floor.
     */
    public EquipSlot slot;

    /**
     * {@code item}, worn in {@code slot}, or in none when that is null.
     */
    public static SavedItem of(ItemInstance item, EquipSlot slot) {
        var data = item.toData();
        var saved = new SavedItem();
        saved.id = data.id;
        saved.enchants = data.enchants;
        saved.levels = data.levels;
        saved.slot = slot;
        return saved;
    }

    /**
     * @throws IllegalArgumentException for an unknown item or enchantment id
     */
    public ItemInstance toItem() {
        var data = new Protocol.ItemData();
        data.id = id;
        data.enchants = enchants;
        data.levels = levels;
        return ItemInstance.of(data);
    }
}
