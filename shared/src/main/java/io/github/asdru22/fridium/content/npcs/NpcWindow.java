package io.github.asdru22.fridium.content.npcs;

/**
 * What an NPC opens for a hero who clicks it, named by its {@link NpcDef}. For each the server has one
 * {@code server/NpcService}, which says what happens in it, and the client one actor, which draws it.
 */
public enum NpcWindow {
    /**
     * Goods for coins, one stock for the whole party.
     */
    TRADE,
    /**
     * Enchantments for coins, each item's offers its own.
     */
    ENCHANT,
    /**
     * An item's level raised to the depth being played, for coins.
     */
    RAISE,
    /**
     * Every skill of the hero forgotten and its points given back, for free.
     */
    RESET
}
