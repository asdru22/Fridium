package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Client side: the effects an entity has, as the server last reported them, for
 * {@link io.github.asdru22.fridium.systems.render.hud.EffectIconSystem} to draw as icons under it, or, for the player's
 * own hero, {@link io.github.asdru22.fridium.systems.render.hud.EffectHudSystem} beside the HUD bars and the character
 * window's effects column.
 */
public final class EffectIconsComponent implements Component {
    private EffectDef[] effects = new EffectDef[0];
    private float[] progress = new float[0];
    private float[] duration = new float[0];
    private float[] power = new float[0];

    /**
     * Replaces the effects with the ones in a snapshot; null for none. {@code duration} is each one's whole time in
     * seconds, {@code power} how strong each is.
     */
    public void sync(String[] ids, float[] progress, float[] duration, float[] power) {
        int n = ids == null ? 0 : ids.length;
        if (effects.length != n) {
            effects = new EffectDef[n];
            this.progress = new float[n];
            this.duration = new float[n];
            this.power = new float[n];
        }
        for (int i = 0; i < n; i++) {
            effects[i] = Effects.get(ids[i]);
            this.progress[i] = progress[i];
            this.duration[i] = duration[i];
            this.power[i] = power[i];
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

    /**
     * How strong effect {@code i} is, for {@link EffectDef#stats(float)}.
     */
    public float power(int i) {
        return power[i];
    }

    /**
     * Adds what the effects change to {@code stats}, a hero's without them; they must be a copy of its own, as nothing
     * takes the changes away again.
     */
    public void addTo(StatsComponent stats) {
        for (int i = 0; i < effects.length; i++) stats.addEffect(effects[i], power[i]);
    }

    /**
     * Seconds effect {@code i} has left.
     */
    public float secondsLeft(int i) {
        return (1 - progress[i]) * duration[i];
    }
}
