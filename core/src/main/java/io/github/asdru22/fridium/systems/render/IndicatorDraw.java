package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.MathUtils;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * An {@link AreaIndicatorComponent}'s ring on the ground, in its colour, filled or an outline, fading in and, if it
 * pulses, throbbing with its age. {@code h} is the
 * height of the ground it lies on. Depth only matters when it is raised. A piece of a circle split over tiles of
 * different heights is drawn only on tile ({@code tileF}, {@code tileG}); a whole one has {@link ShadowQueue#NO_TILE}
 * there.
 */
record IndicatorDraw(float f, float g, float h, AreaIndicatorComponent indicator, float depth, int tileF, int tileG)
    implements WorldDrawable {
    /**
     * Seconds an indicator takes to fade in.
     */
    private static final float FADE_IN = 0.12f;
    /**
     * Pulses per second of an indicator's opacity.
     */
    private static final float PULSE = 2.5f;

    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        // A circle of radius r on the floor spans r * 2 * sqrt(2) tiles across the screen, each 8 pixels wide.
        int width = Math.max(3, Math.round(indicator.radius * 2 * (float) Math.sqrt(2) * 2 * Iso.UNIT));
        var texture = p.textures.ring(width, indicator.fill);
        var screen = p.toScreen(f, g, h);
        float x = screen.x + Iso.SPRITE_CENTER - texture.getWidth() / 2f;
        float y = screen.y + Iso.FEET - texture.getHeight() / 2f;
        float age = indicator.age;
        float fade = Math.min(1, age / FADE_IN);
        float pulse = indicator.pulse ? 0.8f + 0.2f * MathUtils.sin(age * PULSE * MathUtils.PI2) : 1;
        if (tileF == ShadowQueue.NO_TILE) {
            var color = indicator.color;
            p.batch.setColor(color.r, color.g, color.b, color.a * fade * pulse);
            p.batch.draw(texture, p.snap(x), p.snap(y));
        } else {
            p.piece(x, y, texture.getWidth(), texture.getHeight(), Iso.FEET, 0, h, tileF, tileG, indicator.color,
                indicator.color.a * fade * pulse, GroundTextures.ringMask(indicator.fill));
        }
        p.batch.setColor(Color.WHITE);
    }
}
