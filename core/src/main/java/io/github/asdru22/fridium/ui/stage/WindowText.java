package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;

import java.util.function.Supplier;

/**
 * A text in a window over the game: shadowed, and asked for its words and its colour every frame, so it never shows old
 * ones. Null words show nothing.
 */
public final class WindowText extends ShadowLabel {
    private final Supplier<Color> color;
    private final Supplier<String> text;

    public WindowText(UiSkin skin, Color color, Supplier<String> text) {
        this(skin, () -> color, text);
    }

    public WindowText(UiSkin skin, Supplier<Color> color, Supplier<String> text) {
        super(text.get(), skin.plain);
        this.color = color;
        this.text = text;
        setColor(color.get());
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        setText(text.get());
        setColor(color.get());
    }
}
