package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.scenes.scene2d.ui.Label;

import java.util.function.Supplier;

/**
 * A label that asks for its text every frame, so it never shows an old one. A null text shows nothing.
 */
public final class LiveLabel extends Label {
    private final Supplier<String> text;

    public LiveLabel(Supplier<String> text, LabelStyle style) {
        super(text.get(), style);
        this.text = text;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        setText(text.get());
    }
}
