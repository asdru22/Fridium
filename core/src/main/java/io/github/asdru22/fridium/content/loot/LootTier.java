package io.github.asdru22.fridium.content.loot;

import io.github.asdru22.fridium.content.items.ItemDef;

import java.util.List;

/**
 * What can be found from some depth on: items have no level, deeper means other, stronger ones.
 *
 * @param fromDepth first depth it holds for, at least 1
 * @param mobs      what a mob may drop
 * @param chest     what a chest gives; it can give every item of the tier
 */
public record LootTier(int fromDepth, LootTable mobs, LootTable chest) {
    /**
     * Every item of the tier, in a fixed order: what a merchant's stock is drawn from.
     */
    public List<ItemDef> items() {
        return chest.items();
    }
}
