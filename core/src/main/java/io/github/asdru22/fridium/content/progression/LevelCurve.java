package io.github.asdru22.fridium.content.progression;

/**
 * How much XP each hero level takes, and the highest level. One place to tune levelling.
 */
public final class LevelCurve {

    // how many skill points are granted on level up
    private static final int SKILL_POINTS_PER_LEVEL = 1;
    /**
     * The highest level a hero reaches; XP past it is lost.
     */
    public static final int MAX_LEVEL = 30;

    private LevelCurve() {
    }

    /**
     * XP needed to go from {@code level} to the next one: {@code 20 * (level + 1)^1.5}, rounded. 20 from level 0.
     */
    public static int xpToNext(int level) {
        return (int) Math.round(20 * Math.pow(level + 1, 1.5));
    }

    /**
     * Skill points granted for gaining {@code levels} levels.
     */
    public static int getSkillPointsPerLevel(int levels) {
        return SKILL_POINTS_PER_LEVEL * levels;
    }
}
