package io.github.asdru22.fridium.progression;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * What reaching a level brings a hero: skill points on every level, and the one-off {@link Reward}s, each at its own
 * level. The one place these levels live, so the rules that apply them (a level-up's skill points, a locked
 * equipment slot) and those that show them (the level page, the level up) read the same numbers.
 */
public final class LevelRewards {
    /**
     * Skill points granted for each level gained.
     */
    private static final int SKILL_POINTS_PER_LEVEL = 1;

    /**
     * A one-off reward, given once its hero reaches {@link #level}. Named in the bundle as
     * {@code level.reward.<id>}.
     */
    public enum Reward {
        /**
         * The second artefact slot opens: {@link io.github.asdru22.fridium.items.EquipSlot#ARTEFACT_2}.
         */
        ARTEFACT_SLOT_2(5);

        public final int level;

        Reward(int level) {
            this.level = level;
        }
    }

    private LevelRewards() {
    }

    /**
     * Skill points granted for gaining {@code levels} levels.
     */
    public static int skillPoints(int levels) {
        return SKILL_POINTS_PER_LEVEL * levels;
    }

    /**
     * The level {@code reward} comes at; 0 for none, which every hero has from the start.
     */
    public static int levelOf(Reward reward) {
        return reward == null ? 0 : reward.level;
    }

    /**
     * Whether a hero at {@code level} has {@code reward}; true for none.
     */
    public static boolean reached(Reward reward, int level) {
        return level >= levelOf(reward);
    }

    /**
     * The rewards a hero gets going up from level {@code before} to {@code after}, from the lowest level up.
     */
    public static List<Reward> between(int before, int after) {
        return Arrays.stream(Reward.values()).filter(r -> r.level > before && r.level <= after)
            .sorted(Comparator.comparingInt(r -> r.level)).toList();
    }
}
