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

import java.util.Arrays;

/**
 * The first screen of a multiplayer game: the player types a name, then hosts a game on localhost or joins one, chosen
 * with up and down and ENTER or the mouse. Hosting first chooses a new or saved game ({@link HostScreen}); both lead
 * to the {@link RoomScreen}; a third option opens the {@link OptionsScreen}. Shows why the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
    private static final Txt[] OPTIONS = {Txt.MENU_HOST_GAME, Txt.MENU_JOIN_GAME, Txt.MENU_OPTIONS};
    /**
     * Seconds the cursor after the name stays on, then off.
     */
    private static final float BLINK = 0.5f;
    /**
     * The option last chosen, kept for the next menu.
     */
    private static int option;
    /**
     * The name typed, at first the one last played under.
     */
    private String name;

    private final Main main;
    private final InputAdapter typing = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            // Backspace and Enter arrive as characters too: keyDown and render handle them.
            if (character < ' ') return false;
            name = PlayerNames.clean(name + character);
            return true;
        }

        @Override
        public boolean keyDown(int keycode) {
            if (keycode != Keys.BACKSPACE) return false;
            if (!name.isEmpty()) name = name.substring(0, name.length() - 1);
            return true;
        }
    };
    private final MenuPage page;
    private String message;
    private float time;

    public MenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.message = message;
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
        int y = page.begin(Text.get(Txt.MENU_TITLE), 4);
        int line = page.line();
        boolean cursor = (int) (time / BLINK) % 2 == 0 && name.length() < PlayerNames.MAX;
        page.centered(Text.get(Txt.MENU_NAME, name) + (cursor ? "_" : " "), Color.WHITE, y);
        y -= line * 2;
        var rows = Arrays.stream(OPTIONS).map(Text::get).toList();
        page.ui().begin();
        var choice = page.list(rows, y, option);
        page.ui().end();
        option = choice.selected();
        y -= line * rows.size();
        y -= line / 2;
        page.centered(Text.get(Txt.MENU_HINT), MenuPage.DIM, y);
        if (message != null) page.centered(message, MenuPage.ERROR, y - line * 2);
        page.end();
        // Last, as every option disposes this screen.
        if (choice.picked()) start();
    }

    private void start() {
        main.rememberName(name);
        if (OPTIONS[option] == Txt.MENU_OPTIONS) main.options();
        else if (name.isEmpty()) message = Text.get(Txt.MENU_NAME_REQUIRED);
        else if (option == 0) main.chooseGame(name);
        else main.join(name);
    }
}
