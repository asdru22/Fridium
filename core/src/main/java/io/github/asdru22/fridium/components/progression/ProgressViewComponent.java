package io.github.asdru22.fridium.components.progression;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.Protocol;

/**
 * Client side: mirror of the player's level, XP and coins, as the server last reported them in a
 * {@link Protocol.ProgressState}. Read only: the server decides all of it.
 */
public final class ProgressViewComponent implements Component {
    /**
     * False until the first report, so nothing is drawn from made-up values.
     */
    public boolean known;
    public int level;
    /**
     * XP gained since the last level-up.
     */
    public int xp;
    /**
     * XP the next level takes; 0 at the level cap.
     */
    public int xpToNext;
    public int coins;

    public void sync(Protocol.ProgressState state) {
        known = true;
        level = state.level;
        xp = state.xp;
        xpToNext = state.xpToNext;
        coins = state.coins;
    }

    /**
     * How far the XP bar is filled, 0 to 1; full at the level cap.
     */
    public float fraction() {
        return xpToNext <= 0 ? 1 : Math.min(1, xp / (float) xpToNext);
    }
}
