package io.github.asdru22.fridium.items;

/**
 * How rare an item is, lowest first. Data only: clients pick the colour and light beam in
 * {@link io.github.asdru22.fridium.systems.render.RarityLooks}. Enchanting does not change it.
 */
public enum Rarity {
    COMMON, RARE, EPIC, LEGENDARY, MYTHIC
}
