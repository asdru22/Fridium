package io.github.asdru22.fridium.content.loot;

import java.util.List;

/**
 * The tiers of loot by depth. Every item is in exactly one of {@link #ALL}.
 */
public final class LootTiers {
    public static final LootTier FIRST = new LootTier(1, LootTables.ORC, LootTables.CHEST);
    public static final LootTier SECOND = new LootTier(4, LootTables.ORC_2, LootTables.CHEST_2);
    public static final LootTier THIRD = new LootTier(8, LootTables.ORC_3, LootTables.CHEST_3);

    /**
     * Every tier, shallowest first.
     */
    public static final List<LootTier> ALL = List.of(FIRST, SECOND, THIRD);

    private LootTiers() {
    }

    /**
     * The tier of {@code depth} (from 1): the last one starting at or before it.
     *
     * @throws IllegalArgumentException if {@code depth} is below 1
     */
    public static LootTier of(int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth);
        var found = FIRST;
        for (var tier : ALL) if (tier.fromDepth() <= depth) found = tier;
        return found;
    }

    /**
     * What the chest of a boss at {@code depth} gives: more than a common one, from the tier after that of the depth, or
     * of the last with better odds once there is none.
     *
     * @throws IllegalArgumentException if {@code depth} is below 1
     */
    public static LootTable bossChest(int depth) {
        var tier = of(depth);
        if (tier == FIRST) return LootTables.BOSS_CHEST_2;
        return tier == SECOND ? LootTables.BOSS_CHEST_3 : LootTables.CHEST_PRIZE;
    }
}
