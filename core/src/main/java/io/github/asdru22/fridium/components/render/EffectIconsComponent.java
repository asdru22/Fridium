package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the effects an entity has, as the server last reported them, for
 * {@link io.github.asdru22.fridium.systems.render.EffectIconSystem} to draw as icons under it, or, for the player's own
 * hero, {@link io.github.asdru22.fridium.systems.render.EffectHudSystem} beside the HUD bars.
 */
public final class EffectIconsComponent implements Component {
    private EffectDef[] effects = new EffectDef[0];
    private float[] progress = new float[0];

    /**
     * Replaces the effects with the ones in a snapshot; null for none.
     */
    public void sync(String[] ids, float[] progress) {
        int n = ids == null ? 0 : ids.length;
        if (effects.length != n) {
            effects = new EffectDef[n];
            this.progress = new float[n];
        }
        for (int i = 0; i < n; i++) {
            effects[i] = Effects.get(ids[i]);
            this.progress[i] = progress[i];
        }
    }

    public int size() {
        return effects.length;
    }

    public EffectDef effect(int i) {
        return effects[i];
    }

    /**
     * How much of effect {@code i} is over: 0 when it starts, 1 when it ends.
     */
    public float progress(int i) {
        return progress[i];
    }
}
