package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.math.MathUtils;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.LightBeamComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;

/**
 * The light beam over a thing, such as an item or a grave, rising from where its {@code transform} puts it: a vertical
 * gradient from its bottom up, added to what is behind it, brightest at the foot and clear at the top. Sorted just
 * before the thing, so its sprite covers the beam.
 */
record BeamDraw(TransformComponent transform, LightBeamComponent beam, float depth) implements WorldDrawable {
    /**
     * Depth subtracted from a beam, so it is drawn just before the thing it rises from.
     */
    static final float BIAS = 0.003f;
    /**
     * Width in game pixels, opacity at its foot, and how it breathes (pulses per second, share of opacity lost).
     */
    private static final float WIDTH = 4;
    private static final float ALPHA = 0.55f;
    private static final float PULSE = 0.8f;
    private static final float PULSE_DEPTH = 0.25f;

    @Override
    public int layer() {
        return VisualComponent.ACTOR;
    }

    @Override
    public void draw(WorldPainter p) {
        p.plain();
        var screen = p.toScreen(transform.pos);
        var color = beam.color();
        float pulse = 1 - PULSE_DEPTH * (0.5f + 0.5f * MathUtils.sin(p.time * PULSE * MathUtils.PI2));
        float foot = Color.toFloatBits(color.r, color.g, color.b, ALPHA * pulse);
        float top = Color.toFloatBits(color.r, color.g, color.b, 0f);
        float x0 = p.snap(screen.x + beam.centerX() - WIDTH / 2), x1 = x0 + WIDTH;
        float y0 = p.snap(screen.y + beam.footY()), y1 = y0 + beam.height();
        p.corner(0, x0, y0, foot);
        p.corner(1, x0, y1, top);
        p.corner(2, x1, y1, top);
        p.corner(3, x1, y0, foot);
        p.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        p.drawQuad();
        p.batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }
}
