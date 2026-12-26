package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import io.github.asdru22.fridium.render.Palette;

/**
 * A window in the middle of the stage that takes every click while it shows, also those beside it. It fills the stage
 * ({@link UiStage#cover}) or the window it belongs to; what it says goes in {@link #window}.
 */
public abstract class Popup extends Table {
    /**
     * The framed part in the middle.
     */
    protected final Table window = new Table();

    /**
     * {@code dim} lies over everything behind the window, {@code border} around it.
     */
    protected Popup(UiSkin skin, Color dim, Color border) {
        window.setBackground(skin.box(border, Palette.PANEL));
        window.setTouchable(Touchable.enabled);
        setBackground(skin.backdrop(dim));
        setTouchable(Touchable.enabled);
        add(window);
        addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                // Not on the window or anything in it.
                if (event.getTarget() == Popup.this) clickedBeside();
            }
        });
    }

    /**
     * Called for a click beside the window, which does nothing unless overridden.
     */
    protected void clickedBeside() {
    }
}
