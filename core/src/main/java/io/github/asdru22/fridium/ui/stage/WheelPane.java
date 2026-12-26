package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import io.github.asdru22.fridium.systems.render.PixelFont;

/**
 * A page as wide as its room that scrolls up and down when it is taller, a step per notch of the wheel over it or by the
 * bar that shows then.
 */
public final class WheelPane extends ScrollPane {
    /**
     * What one notch scrolls, in font pixels.
     */
    private final int step;

    /**
     * Scrolls a line of text per notch.
     */
    public WheelPane(UiSkin skin, Actor page) {
        this(skin, page, PixelFont.LINE);
    }

    public WheelPane(UiSkin skin, Actor page, int step) {
        super(page, skin.scroll);
        this.step = step;
        setFlickScroll(false);
        setSmoothScrolling(false);
        setOverscroll(false, false);
        setScrollingDisabled(true, false);
        setFadeScrollBars(false);
    }

    @Override
    protected float getMouseWheelY() {
        return step;
    }
}
