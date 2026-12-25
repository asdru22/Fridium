package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import io.github.asdru22.fridium.systems.render.PixelFont;

/**
 * A page as wide as its room that scrolls up and down when it is taller, a line per notch of the wheel over it or by the
 * bar that shows then.
 */
public final class WheelPane extends ScrollPane {
    public WheelPane(UiSkin skin, Actor page) {
        super(page, skin.scroll);
        setFlickScroll(false);
        setSmoothScrolling(false);
        setOverscroll(false, false);
        setScrollingDisabled(true, false);
        setFadeScrollBars(false);
    }

    @Override
    protected float getMouseWheelY() {
        return PixelFont.LINE;
    }
}
