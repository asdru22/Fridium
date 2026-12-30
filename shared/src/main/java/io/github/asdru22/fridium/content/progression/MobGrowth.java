package io.github.asdru22.fridium.content.progression;

/**
 * The level of a mob where it spawns, and what its health, damage and XP are multiplied by there. The one place the growth per depth is tuned:
 * each depth multiplies the one before, and heroes stop growing while mobs never do, so these rates and the maximum
 * hero level ({@link LevelCurve#MAX_LEVEL}) decide how far a run can go.
 *
 * @param level  the depth, shown beside its health bar; says as much as the level of an item found there
 * @param health what its max health is multiplied by
 * @param damage what its damage is multiplied by
 * @param xp     what the XP it gives is multiplied by
 */
public record MobGrowth(int level, double health, double damage, double xp) {
    /**
     * A mob as defined: depth 1, and any level that is no room of the run.
     */
    public static final MobGrowth NONE = new MobGrowth(1, 1, 1, 1);
    /**
     * What each depth multiplies the factors of the one before by.
     */
    private static final double HEALTH_PER_DEPTH = 1.1, DAMAGE_PER_DEPTH = 1.09, XP_PER_DEPTH = 1.15;

    /**
     * The level and factors of a room at {@code depth}, 1 being the first of the run.
     */
    public static MobGrowth atDepth(int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth + " below 1");
        int steps = depth - 1;
        return new MobGrowth(depth, Math.pow(HEALTH_PER_DEPTH, steps), Math.pow(DAMAGE_PER_DEPTH, steps),
            Math.pow(XP_PER_DEPTH, steps));
    }

    /**
     * This growth with {@code times} as much health, as for a bigger party; the level stays.
     */
    public MobGrowth tougher(double times) {
        return new MobGrowth(level, health * times, damage, xp);
    }
}
