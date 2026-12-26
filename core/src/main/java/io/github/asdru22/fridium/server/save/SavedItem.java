package io.github.asdru22.fridium.server.save;

import io.github.asdru22.fridium.content.items.Items;
import io.github.asdru22.fridium.items.Enchant;
import io.github.asdru22.fridium.items.EquipSlot;
import io.github.asdru22.fridium.items.ItemInstance;
import io.github.asdru22.fridium.items.Offers;
import io.github.asdru22.fridium.net.Protocol;

import java.util.List;

/**
 * One item as a save keeps it. A class of its own, so a change of the message {@link Protocol.ItemData} does not
 * change what saves hold, and it holds what a client must not know. Ids only, plain fields for the JSON reader.
 */
public final class SavedItem {
    public String id;
    /**
     * Enchantment ids, and the level of each at the same index.
     */
    public String[] enchants;
    public int[] levels;
    /**
     * Enchantment ids an enchanter offers for it, and the level of each at the same index; null if none saw it, empty
     * if nothing is left to offer.
     */
    public String[] offers;
    public int[] offerLevels;
    /**
     * Decides the offers after these ({@link Offers#next}), so loading an older save never gives other ones.
     */
    public long offerSeed;
    /**
     * The slot it is worn in; null for one in the bag or on the floor.
     */
    public EquipSlot slot;

    /**
     * {@code item}, worn in {@code slot}, or in none when that is null.
     */
    public static SavedItem of(ItemInstance item, EquipSlot slot) {
        var saved = new SavedItem();
        saved.id = item.def().id();
        saved.enchants = ids(item.enchants());
        saved.levels = levels(item.enchants());
        if (item.offers() != null) {
            saved.offers = ids(item.offers().list());
            saved.offerLevels = levels(item.offers().list());
            saved.offerSeed = item.offers().next();
        }
        saved.slot = slot;
        return saved;
    }

    /**
     * @throws IllegalArgumentException for an unknown item or enchantment id
     */
    public ItemInstance toItem() {
        return new ItemInstance(Items.get(id), ItemInstance.enchants(enchants, levels),
            offers == null ? null : Offers.of(ItemInstance.enchants(offers, offerLevels), offerSeed));
    }

    private static String[] ids(List<Enchant> enchants) {
        return enchants.stream().map(e -> e.def().id()).toArray(String[]::new);
    }

    private static int[] levels(List<Enchant> enchants) {
        return enchants.stream().mapToInt(Enchant::level).toArray();
    }
}
