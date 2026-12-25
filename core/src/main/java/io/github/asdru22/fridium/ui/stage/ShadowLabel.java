package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import io.github.asdru22.fridium.render.Palette;

/**
 * A label over a {@link Palette#SHADOW} copy of itself one font pixel below, as
 * {@link io.github.asdru22.fridium.systems.render.PixelKit#text} draws text.
 */
public class ShadowLabel extends Label {
    private final Color shadow = new Color();

    public ShadowLabel(String text, LabelStyle style) {
        super(text, style);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        shadow.set(Palette.SHADOW);
        shadow.a *= getColor().a * parentAlpha;
        var text = getBitmapFontCache();
        text.tint(shadow);
        text.setPosition(getX(), getY() - getFontScaleY());
        text.draw(batch);
        super.draw(batch, parentAlpha);
    }
}
