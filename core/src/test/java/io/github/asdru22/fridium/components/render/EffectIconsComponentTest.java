package io.github.asdru22.fridium.components.render;

import io.github.asdru22.fridium.content.effects.Effects;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EffectIconsComponentTest {
    @Test
    void secondsLeftComeFromProgressAndDuration() {
        var icons = new EffectIconsComponent();
        icons.sync(new String[]{Effects.STRENGTH.id()}, new float[]{0.25f}, new float[]{8}, new float[]{1});
        assertEquals(Effects.STRENGTH, icons.effect(0));
        assertEquals(6, icons.secondsLeft(0), 1e-5);
    }

    @Test
    void noneLeftWhenOver() {
        var icons = new EffectIconsComponent();
        icons.sync(new String[]{Effects.STRENGTH.id()}, new float[]{1}, new float[]{8}, new float[]{1});
        assertEquals(0, icons.secondsLeft(0), 1e-5);
    }

    @Test
    void nullClearsTheEffects() {
        var icons = new EffectIconsComponent();
        icons.sync(new String[]{Effects.STRENGTH.id()}, new float[]{0}, new float[]{8}, new float[]{1});
        icons.sync(null, null, null, null);
        assertEquals(0, icons.size());
    }
}
