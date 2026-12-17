package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

/**
 * The player types the name others see it by, kept for every later game: asked once before the first menu, and again
 * only from the options of the menu, never during a game. ENTER keeps it, then goes on to {@code done}; Escape goes
 * there unchanged, unless there is no name yet.
 */
public final class NameScreen extends ScreenAdapter {
    /**
     * Seconds the cursor after the name stays on, then off.
     */
    private static final float BLINK = 0.5f;

    private final Main main;
    private final Runnable done;
    private final MenuPage page;
    private String name;
    private String message;
    private float time;
    private boolean finished;

    private final InputAdapter typing = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            // Backspace, Enter and Escape arrive as characters too: keyDown handles them.
            if (character < ' ') return false;
            name = PlayerNames.clean(name + character);
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            switch (keycode) {
                case Keys.BACKSPACE -> {
                    if (!name.isEmpty()) name = name.substring(0, name.length() - 1);
                }
                case Keys.ENTER, Keys.NUMPAD_ENTER -> {
                    if (name.isEmpty()) message = Text.get(Txt.MENU_NAME_REQUIRED);
                    else {
                        main.rememberName(name);
                        finished = true;
                    }
                }
                case Keys.ESCAPE -> finished = !main.lastName().isEmpty();
                default -> {
                    return false;
                }
            }
            return true;
        }
    };

    public NameScreen(Main main, PixelKit kit, Runnable done) {
        this.main = main;
        this.done = done;
        name = main.lastName();
        page = new MenuPage(kit);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(typing);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == typing) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        time += delta;
        int y = page.begin(Text.get(Txt.NAME_TITLE), 2);
        int line = page.line();
        boolean cursor = (int) (time / BLINK) % 2 == 0 && name.length() < PlayerNames.MAX;
        page.centered(Text.get(Txt.MENU_NAME, name) + (cursor ? "_" : " "), Color.WHITE, y);
        y -= line * 2;
        var hint = main.lastName().isEmpty() ? Txt.NAME_HINT : Txt.NAME_HINT_BACK;
        page.centered(Text.get(hint), MenuPage.DIM, y);
        if (message != null) page.centered(message, MenuPage.ERROR, y - line * 2);
        page.end();
        // Last, as going on disposes this screen.
        if (finished) done.run();
    }
}
