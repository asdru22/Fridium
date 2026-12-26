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
     * What {@link #above} gives past the last tier: the same items, with better odds. Not one of {@link #ALL}.
     */
    public static final LootTier PRIZE = new LootTier(THIRD.fromDepth(), THIRD.mobs(), LootTables.CHEST_PRIZE);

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
     * The tier after that of {@code depth}, for a prize such as a boss's chest; {@link #PRIZE} once there is none.
     *
     * @throws IllegalArgumentException if {@code depth} is below 1
     */
    public static LootTier above(int depth) {
        int next = ALL.indexOf(of(depth)) + 1;
        return next < ALL.size() ? ALL.get(next) : PRIZE;
    }
}
