package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.content.progression.LevelCurve;

/**
 * Client side: how far a hero is along the level page's road, a node per level from 0 to {@link LevelCurve#MAX_LEVEL}.
 *
 * @param level    the hero's level
 * @param fraction how much of the XP for the next level it has, 0 to 1
 */
public record LevelRoad(int level, float fraction) {
    /**
     * Where a node is, seen from the hero.
     */
    public enum State {
        REACHED(Palette.READY), NEXT(Color.WHITE), AHEAD(Palette.LOCKED);

        /**
         * The colour of what is written beside the node.
         */
        public final Color text;

        State(Color text) {
            this.text = text;
        }
    }

    public State state(int node) {
        if (node <= level) return State.REACHED;
        return node == level + 1 ? State.NEXT : State.AHEAD;
    }

    /**
     * How much of the line from {@code node} to the next one is behind the hero, 0 to 1.
     */
    public float walked(int node) {
        if (node < level) return 1;
        return node == level ? fraction : 0;
    }

    /**
     * The node to look at first: the next level's, or the last.
     */
    public int focus() {
        return Math.min(level + 1, LevelCurve.MAX_LEVEL);
    }
}
