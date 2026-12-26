package io.github.asdru22.fridium.content.loot;

/**
 * What a kind of mob may drop, by the tier of the depth it lives at: the same mob gives other items deeper down.
 */
@FunctionalInterface
public interface MobDrops {
    /**
     * What any mob of the tier drops.
     */
    MobDrops OF_TIER = LootTier::mobs;

    LootTable in(LootTier tier);
}
