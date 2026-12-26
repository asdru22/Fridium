package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.progression.LevelRewards;

/**
 * Client side: the looks of a level's node on the level page's road, by what the level is. Sizes are in font pixels.
 */
public enum LevelNode {
    /**
     * Level 0, where every hero starts: a square.
     */
    START(17, Palette.XP_FILL, Palette.LOCKED) {
        @Override
        public int width(int row, int size) {
            return size;
        }
    },
    /**
     * A level that gives skill points only.
     */
    LEVEL(17, Palette.XP_FILL, Palette.LOCKED),
    /**
     * A level with a one-off {@link LevelRewards.Reward}: larger, and gold even from afar.
     */
    MILESTONE(LevelNode.LARGEST, Palette.GOLD, Palette.GOLD);

    /**
     * The largest {@link #size} of all.
     */
    public static final int LARGEST = 21;

    /**
     * Width and height, border included. Odd, so a node has a middle pixel.
     */
    public final int size;
    /**
     * Its colour once it is reached or next, and before that.
     */
    public final Color near, far;

    LevelNode(int size, Color near, Color far) {
        this.size = size;
        this.near = near;
        this.far = far;
    }

    public static LevelNode of(int level) {
        if (level == 0) return START;
        return LevelRewards.between(level - 1, level).isEmpty() ? LEVEL : MILESTONE;
    }

    /**
     * How many pixels of {@code row}, 0 to {@code size - 1}, are inside this shape drawn {@code size} pixels large,
     * which is odd: a circle unless a node says otherwise.
     */
    public int width(int row, int size) {
        float radius = size / 2f;
        int fromMiddle = row - size / 2;
        return 2 * (int) Math.sqrt(radius * radius - fromMiddle * fromMiddle) + 1;
    }
}
