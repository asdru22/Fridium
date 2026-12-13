package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Added by {@link io.github.asdru22.fridium.systems.combat.DeathSystem} when health reaches 0. The entity freezes on its
 * current frame, flashes white, then flickers and fades out; when {@link #finished()} it is despawned.
 */
public final class DyingComponent implements Component {
    public static final float DURATION = 0.8f;
    private static final float FLASH = 0.15f;
    private static final float FLICKER_START = 0.3f;
    private static final float FLICKER_RATE = 20;
    private static final float FADE_START = 0.4f;

    private float elapsed;

    public void tick(float delta) {
        elapsed += delta;
    }

    public boolean finished() {
        return elapsed >= DURATION;
    }

    /**
     * White flash at the moment of death, from 1 down to 0.
     */
    public float flash() {
        return Math.max(0, 1 - elapsed / FLASH);
    }

    /**
     * False on the hidden half of each flicker.
     */
    public boolean visible() {
        return elapsed < FLICKER_START || (int) (elapsed * FLICKER_RATE) % 2 == 0;
    }

    public float alpha() {
        return Math.clamp(1 - (elapsed - FADE_START) / (DURATION - FADE_START), 0f, 1f);
    }
}
