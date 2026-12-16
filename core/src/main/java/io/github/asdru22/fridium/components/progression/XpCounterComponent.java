package io.github.asdru22.fridium.components.progression;

import io.github.asdru22.fridium.content.progression.LevelCurve;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the XP the HUD has yet to show. The server's XP ({@link ProgressViewComponent}) already holds what the
 * dust specks are still carrying to the hero, so the HUD shows that minus the XP in flight, and ticks up as each speck
 * lands.
 */
public final class XpCounterComponent implements Component {
    /**
     * XP on its way to the hero.
     */
    public int inFlight;
    /**
     * All XP that ever landed, so the HUD can tell how much just did.
     */
    public int landed;

    public void launched(int amount) {
        inFlight += amount;
    }

    public void landed(int amount) {
        inFlight = Math.max(0, inFlight - amount);
        landed += amount;
    }

    /**
     * What the HUD shows of the server's progress. XP in flight may reach back over a level-up.
     */
    public Shown shown(ProgressViewComponent progress) {
        int level = progress.level;
        int xp = progress.xp - inFlight;
        while (xp < 0 && level > 0) xp += LevelCurve.xpToNext(--level);
        int toNext = level == progress.level ? progress.xpToNext : LevelCurve.xpToNext(level);
        return new Shown(level, toNext <= 0 ? 1 : Math.clamp(xp / (float) toNext, 0, 1));
    }

    /**
     * The level, and how full the XP bar is, 0 to 1.
     */
    public record Shown(int level, float fraction) {
    }
}
