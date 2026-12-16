package io.github.asdru22.fridium.items;

/**
 * How rare an item is, lowest first. Data only: clients pick the colour and light beam in
 * {@link io.github.asdru22.fridium.systems.render.RarityLooks}. Enchanting does not change it.
 */
public enum Rarity {
    COMMON(5), RARE(15), EPIC(40), LEGENDARY(100), MYTHIC(250);

    /**
     * Coins an item of this rarity sells for, unless the item says otherwise
     * ({@link io.github.asdru22.fridium.content.items.ItemDef#value}).
     */
    public final int value;

    Rarity(int value) {
        this.value = value;
    }
}
