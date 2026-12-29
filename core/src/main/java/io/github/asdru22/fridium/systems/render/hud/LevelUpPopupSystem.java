package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.math.Interpolation;
import io.github.asdru22.fridium.client.LevelWatch;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Client side: when the player's level up shows and how far its animation is; {@link LevelUpPopup} draws it. It pops in
 * oversized and settles, holds, then drifts up as it fades. A level gained while it shows starts it over with what all
 * those levels gave together. Add it after the systems that move XP and before {@link StageSystem}.
 */
public final class LevelUpPopupSystem implements GameSystem {
    /**
     * Seconds the title takes to settle, then the lines under it to appear; when the fade starts, and the end.
     */
    static final float SETTLE = 0.3f, LINES = 0.2f, FADE = 2f, END = 2.5f;
    /**
     * How many times its size the title starts at.
     */
    private static final float OVERSIZE = 2;
    /**
     * Font pixels it drifts up while it fades.
     */
    private static final float DRIFT = 10;

    private final LevelWatch watch;
    private int before, level;
    /**
     * Seconds since it started; {@link #END} or more while nothing shows.
     */
    private float age = END;

    public LevelUpPopupSystem(LevelWatch watch) {
        this.watch = watch;
    }

    @Override
    public void update(World world, float delta) {
        age += delta;
        int gained = watch.gained();
        if (gained == 0) return;
        if (!showing()) before = watch.level() - gained;
        level = watch.level();
        age = 0;
    }

    public boolean showing() {
        return age < END;
    }

    /**
     * The level before the levels it tells of.
     */
    public int before() {
        return before;
    }

    /**
     * The level reached.
     */
    public int level() {
        return level;
    }

    /**
     * How large the title is, 1 once settled.
     */
    public float titleScale() {
        return Interpolation.pow2Out.apply(OVERSIZE, 1, Math.min(1, age / SETTLE));
    }

    /**
     * How opaque all of it is, 0 to 1.
     */
    public float alpha() {
        return 1 - faded();
    }

    /**
     * How opaque the lines under the title are, 0 to 1, beside {@link #alpha}.
     */
    public float linesAlpha() {
        return Math.clamp((age - SETTLE) / LINES, 0, 1);
    }

    /**
     * Font pixels it has drifted up.
     */
    public float rise() {
        return DRIFT * faded();
    }

    private float faded() {
        return Math.clamp((age - FADE) / (END - FADE), 0, 1);
    }
}
