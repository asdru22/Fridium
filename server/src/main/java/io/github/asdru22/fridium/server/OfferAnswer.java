package io.github.asdru22.fridium.server;

/**
 * What became of a player's click on what is offered for one of its items: by an enchanter ({@link EnchantService}) or a
 * blacksmith ({@link SmithService}).
 */
enum OfferAnswer {
    /**
     * Paid and on the item.
     */
    BOUGHT,
    /**
     * Not what the player saw any more: the item is elsewhere, it or its offers changed, or there is no living hero.
     * Nothing changed, and there is nothing to tell the player, whose client has or is about to get the item as it is.
     */
    GONE,
    /**
     * The offer stands but costs more than the player has. Nothing changed.
     */
    TOO_POOR
}
