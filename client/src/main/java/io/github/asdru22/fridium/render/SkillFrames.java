package io.github.asdru22.fridium.render;

import io.github.asdru22.fridium.content.skills.SkillKind;

import java.util.EnumMap;
import java.util.Map;

/**
 * The frame a skill of each {@link SkillKind} is drawn in, in the skill tree.
 */
public final class SkillFrames {
    /**
     * A square of {@code size} game pixels with {@code cut} pixels taken diagonally off each corner, edged by a rim of
     * {@code rim} pixels; {@code doubled} adds a second rim inside the first.
     */
    public record Frame(int size, int cut, int rim, boolean doubled) {
        /**
         * Game pixels left out at each end of the row {@code row}, counted from either edge.
         */
        public static int inset(int size, int cut, int row) {
            return Math.max(0, cut - Math.min(row, size - 1 - row));
        }
    }

    private static final Frame UPGRADE = new Frame(18, 0, 1, false);
    private static final Map<SkillKind, Frame> ALL = new EnumMap<>(Map.of(
        SkillKind.ABILITY, new Frame(22, 0, 2, false),
        SkillKind.STAT, new Frame(16, 5, 1, false),
        SkillKind.UPGRADE, UPGRADE,
        SkillKind.POWER, UPGRADE,
        SkillKind.VERSION, UPGRADE,
        // A diamond.
        SkillKind.CHANGE, new Frame(22, 10, 2, false),
        // An octagon.
        SkillKind.MILESTONE, new Frame(22, 6, 2, false),
        SkillKind.FINAL_FORM, new Frame(22, 0, 2, true)));

    private SkillFrames() {
    }

    public static Frame of(SkillKind kind) {
        return ALL.get(kind);
    }
}
