package io.github.asdru22.fridium.server;

import io.github.asdru22.fridium.strings.Txt;


/**
 * What became of a player's wish to buy from a merchant ({@link TradeService}).
 */
enum TradeAnswer {
    /**
     * Paid and in the bag.
     */
    BOUGHT(null),
    /**
     * Someone bought it before. Nothing changed.
     */
    SOLD(Txt.TRADE_GONE),
    /**
     * The bag has no free cell. Nothing changed.
     */
    BAG_FULL(Txt.TRADE_BAG_FULL),
    /**
     * It costs more than the player has. Nothing changed.
     */
    TOO_POOR(Txt.TRADE_TOO_POOR);

    /**
     * What the player is told, or null for a purchase.
     */
    final Txt refusal;

    TradeAnswer(Txt refusal) {
        this.refusal = refusal;
    }
}
