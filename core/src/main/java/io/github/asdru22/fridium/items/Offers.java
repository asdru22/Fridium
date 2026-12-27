package io.github.asdru22.fridium.items;

import io.github.asdru22.fridium.random.Seeds;

import java.util.List;

/**
 * What an enchanter sells for one item: made when one first sees it, then the item's own ({@link ItemInstance#offers}),
 * so no other enchanter and no reload makes others. Only a purchase does. {@link OfferRoll} decides what is in it.
 *
 * @param list   the enchantments on sale, each another one; empty once nothing is left to buy, and for what holds none
 * @param ticket names these offers and no others: a purchase says it, so the server knows the client saw them.
 * @param next   the seed of the offers after a purchase; 0 on a client, which must not know it
 */
public record Offers(List<Enchant> list, int ticket, long next) {
    public Offers {
        list = List.copyOf(list);
    }

    /**
     * Offers of {@code list}, their ticket following from {@code next}, which no other offers have.
     */
    public static Offers of(List<Enchant> list, long next) {
        return new Offers(list, (int) Seeds.of(next, "ticket"), next);
    }
}
