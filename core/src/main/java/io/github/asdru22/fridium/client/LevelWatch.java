package io.github.asdru22.fridium.client;

import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;

/**
 * Notices when the player's level goes up on the HUD, which is once the XP that did it has flown into the hero. Each who
 * wants to know has its own.
 */
public final class LevelWatch {
    private final ProgressViewComponent progress;
    private final XpCounterComponent xp;
    /**
     * The level last shown; negative before the server's first report, which is no level up.
     */
    private int level = -1;

    public LevelWatch(ProgressViewComponent progress, XpCounterComponent xp) {
        this.progress = progress;
        this.xp = xp;
    }

    /**
     * Levels gained since last asked; 0 for levels lost.
     */
    public int gained() {
        if (!progress.known) return 0;
        int before = level;
        level = xp.shown(progress).level();
        return before < 0 ? 0 : Math.max(0, level - before);
    }

    /**
     * The level shown when last asked for {@link #gained}.
     */
    public int level() {
        return level;
    }
}
