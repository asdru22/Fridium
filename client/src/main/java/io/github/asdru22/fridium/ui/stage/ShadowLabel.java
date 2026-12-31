package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;

/**
 * A label over a {@link Palette#SHADOW} copy of itself one font pixel below, as
 * {@link io.github.asdru22.fridium.render.PixelKit#text} draws text, its icons in their own colours too.
 */
public class ShadowLabel extends Label {
    private final Color tint = new Color();

    public ShadowLabel(String text, LabelStyle style) {
        super(text, style);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float alpha = getColor().a * parentAlpha;
        var text = getBitmapFontCache();
        tint.set(Palette.SHADOW);
        tint.a *= alpha;
        text.tint(tint);
        text.setPosition(getX(), getY() - getFontScaleY());
        text.draw(batch);
        // Not left to the label, which would colour the icons like the letters.
        tint.set(getColor());
        tint.a = alpha;
        if (getStyle().fontColor != null) tint.mul(getStyle().fontColor);
        text.tint(tint);
        tint.set(1, 1, 1, tint.a);
        int i = 0;
        for (var layout : text.getLayouts()) for (var run : layout.runs) for (var glyph : run.glyphs) {
            if (PixelFont.isIcon(glyph.id)) text.setColors(tint, i, i + 1);
            i++;
        }
        text.setPosition(getX(), getY());
        text.draw(batch);
    }
}
