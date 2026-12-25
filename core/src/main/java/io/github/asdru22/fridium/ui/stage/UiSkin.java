package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.function.Supplier;

/**
 * The look of every Scene2D widget, made once by {@link io.github.asdru22.fridium.Main}: styles built from the
 * {@link Palette}, the white pixel and the font of a {@link PixelKit}. All sizes are font pixels, the unit of a
 * {@link UiStage}. Never change a style in place.
 */
public final class UiSkin {
    /**
     * Font pixels between a button's border and its text, on either side.
     */
    private static final int BUTTON_PADDING = 4;

    public final LabelStyle plain, dim, title, error;
    public final TextButtonStyle button;
    public final TextFieldStyle field;
    private final PixelKit kit;

    public UiSkin(PixelKit kit) {
        this.kit = kit;
        var font = kit.font().bitmap();
        plain = new LabelStyle(font, Color.WHITE);
        dim = new LabelStyle(font, Palette.DIM);
        title = new LabelStyle(font, Palette.TITLE);
        error = new LabelStyle(font, Palette.DENIED);
        button = button(font);
        field = field(font);
    }

    private TextFieldStyle field(BitmapFont font) {
        var cursor = fill(Color.WHITE);
        cursor.setMinWidth(1);
        return new TextFieldStyle(font, Color.WHITE, cursor, fill(Palette.LOCKED), box(Palette.DIM, Palette.PANEL));
    }

    private Drawable fill(Color color) {
        return new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                kit.rect(color, batch.getColor().a, x, y, width, height);
            }
        };
    }

    private TextButtonStyle button(BitmapFont font) {
        var style = new TextButtonStyle(box(Palette.OUTLINE, Palette.READY), box(Color.WHITE, Palette.PRESSED), null, font);
        style.over = box(Color.WHITE, Palette.READY);
        style.disabled = box(Palette.OUTLINE, Palette.LOCKED);
        style.fontColor = Color.WHITE;
        style.disabledFontColor = Palette.DIM;
        return style;
    }

    /**
     * What widgets that draw themselves draw with.
     */
    public PixelKit kit() {
        return kit;
    }

    /**
     * The heading of a screen: {@code text}, asked every frame, twice as large as the rest.
     */
    public Label heading(Supplier<String> text) {
        var heading = new LiveLabel(text, title);
        heading.setFontScale(2);
        return heading;
    }

    /**
     * {@code color} all over a widget that fills the window, and over the strip narrower than a font pixel which the
     * whole font pixels of {@link UiStage#table} leave at its edges.
     */
    public Drawable backdrop(Color color) {
        return new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                kit.rect(color, batch.getColor().a, x, y, width + 1, height + 1);
            }
        };
    }

    /**
     * A box filled with {@code fill} in a border one font pixel wide.
     */
    public Drawable box(Color border, Color fill) {
        var box = new BaseDrawable() {
            @Override
            public void draw(Batch batch, float x, float y, float width, float height) {
                // A tint such as a fading parent's is in the batch's colour already.
                float alpha = batch.getColor().a;
                kit.rect(border, alpha, x, y, width, height);
                kit.rect(fill, alpha, x + 1, y + 1, width - 2, height - 2);
            }
        };
        box.setLeftWidth(1 + BUTTON_PADDING);
        box.setRightWidth(1 + BUTTON_PADDING);
        box.setTopHeight(1);
        box.setBottomHeight(1);
        return box;
    }
}
