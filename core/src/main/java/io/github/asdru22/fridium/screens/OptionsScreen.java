package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.ui.OptionsPanel;

/**
 * The {@link OptionsPanel} opened from the menu; its back row or Escape steps up a page, then returns there.
 */
public final class OptionsScreen extends ScreenAdapter {
    private final Main main;
    private final OptionsPanel panel;
    private final GdxRawInput input;

    /**
     * {@code input} is what {@code panel} reads; its wheel hears input events while this screen shows.
     */
    public OptionsScreen(Main main, OptionsPanel panel, GdxRawInput input) {
        this.main = main;
        this.panel = panel;
        this.input = input;
        panel.open();
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(input.wheel());
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == input.wheel()) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        if (!panel.capturing() && Gdx.input.isKeyJustPressed(Keys.ESCAPE)) panel.back();
        panel.update();
        input.endFrame();
        // Last, as leaving disposes this screen.
        if (!panel.isOpen()) main.showMenu(null);
    }
}
