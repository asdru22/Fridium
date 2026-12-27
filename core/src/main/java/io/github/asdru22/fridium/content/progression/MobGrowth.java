package io.github.asdru22.fridium.content.progression;

/**
 * What a mob's health, damage and XP are multiplied by where it spawns. The one place the growth per depth is tuned:
 * each depth multiplies the one before, and heroes stop growing while mobs never do, so these rates and the maximum
 * hero level ({@link LevelCurve#MAX_LEVEL}) decide how far a run can go.
 *
 * @param health what its max health is multiplied by
 * @param damage what its damage is multiplied by
 * @param xp     what the XP it gives is multiplied by
 */
public record MobGrowth(double health, double damage, double xp) {
    /**
     * A mob as defined: depth 1, and any level that is no room of the run.
     */
    public static final MobGrowth NONE = new MobGrowth(1, 1, 1);
    /**
     * What each depth multiplies the factors of the one before by.
     */
    private static final MobGrowth PER_DEPTH = new MobGrowth(1.1, 1.09, 1.15);

    /**
     * The factors of a room at {@code depth}, 1 being the first of the run.
     */
    public static MobGrowth atDepth(int depth) {
        if (depth < 1) throw new IllegalArgumentException("depth " + depth + " below 1");
        int steps = depth - 1;
        return new MobGrowth(Math.pow(PER_DEPTH.health, steps), Math.pow(PER_DEPTH.damage, steps),
            Math.pow(PER_DEPTH.xp, steps));
    }

    /**
     * These factors with {@code times} as much health, as for a bigger party.
     */
    public MobGrowth tougher(double times) {
        return new MobGrowth(health * times, damage, xp);
    }
}
