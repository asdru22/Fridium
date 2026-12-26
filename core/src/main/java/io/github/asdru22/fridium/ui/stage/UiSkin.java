package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane.ScrollPaneStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton.TextButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.BaseDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.sounds.SoundRef;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * The look and sound of every Scene2D widget, made once by {@link io.github.asdru22.fridium.Main}: styles built from the
 * {@link Palette}, the white pixel and the font of a {@link PixelKit}. All sizes are font pixels, the unit of a
 * {@link UiStage}. Never change a style in place. What a widget sounds like goes through {@link #play}.
 */
public final class UiSkin {
    /**
     * Font pixels between a button's border and its text, on either side.
     */
    private static final int BUTTON_PADDING = 4;
    /**
     * Font pixels a scroll bar takes and how much of them it fills, at the right.
     */
    private static final int SCROLL_ROOM = 5, SCROLL_WIDTH = 2;
    private static final Color TAB_SHOWN = new Color(0.18f, 0.18f, 0.27f, 1f);

    public final LabelStyle plain, dim, title, error;
    public final TextButtonStyle button, tab;
    public final TextFieldStyle field;
    public final ScrollPaneStyle scroll;
    private final PixelKit kit;
    private final Consumer<SoundRef> speaker;

    /**
     * {@code speaker} plays the sounds of the interface.
     */
    public UiSkin(PixelKit kit, Consumer<SoundRef> speaker) {
        this.kit = kit;
        this.speaker = speaker;
        var font = kit.font().bitmap();
        plain = new LabelStyle(font, Color.WHITE);
        dim = new LabelStyle(font, Palette.DIM);
        title = new LabelStyle(font, Palette.TITLE);
        error = new LabelStyle(font, Palette.DENIED);
        button = button(font);
        tab = tab(font);
        scroll = scroll();
        field = field(font);
    }

    private TextFieldStyle field(BitmapFont font) {
        var cursor = fill(Color.WHITE);
        cursor.setMinWidth(1);
        return new TextFieldStyle(font, Color.WHITE, cursor, fill(Palette.LOCKED), box(Palette.DIM, Palette.PANEL));
    }

    /**
     * {@code color} all over, nothing for no size.
     */
    public Drawable fill(Color color) {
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
     * A window's tab, checked while it shows.
     */
    private TextButtonStyle tab(BitmapFont font) {
        var style = new TextButtonStyle(box(Palette.OUTLINE, Palette.PANEL), null, box(Palette.OUTLINE, TAB_SHOWN), font);
        style.over = box(Color.WHITE, Palette.PANEL);
        style.checkedOver = box(Color.WHITE, TAB_SHOWN);
        style.fontColor = Palette.DETAIL;
        style.overFontColor = Color.WHITE;
        style.checkedFontColor = Palette.GOLD;
        style.checkedOverFontColor = Palette.GOLD;
        return style;
    }

    private ScrollPaneStyle scroll() {
        var room = new BaseDrawable();
        room.setMinWidth(SCROLL_ROOM);
        var knob = fill(Palette.LOCKED);
        knob.setMinWidth(SCROLL_WIDTH);
        knob.setMinHeight(SCROLL_ROOM);
        return new ScrollPaneStyle(null, null, null, room, knob);
    }

    /**
     * Plays {@code sound} once, at full volume in the middle.
     */
    public void play(SoundRef sound) {
        speaker.accept(sound);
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
