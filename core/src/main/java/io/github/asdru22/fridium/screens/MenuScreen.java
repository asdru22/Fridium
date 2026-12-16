package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

/**
 * The first screen of a multiplayer game: the player types a name, then hosts a game on localhost or joins one, chosen
 * with up and down and ENTER. Both lead to the {@link RoomScreen}. Shows why the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
    private static final Txt[] OPTIONS = {Txt.MENU_HOST_GAME, Txt.MENU_JOIN_GAME};
    private static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color ERROR = new Color(1f, 0.4f, 0.4f, 1f);
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window.
     */
    private static final int MIN_SIZE = 3;
    /**
     * Seconds the cursor after the name stays on, then off.
     */
    private static final float BLINK = 0.5f;
    /**
     * The name last typed and the option last chosen, kept for the next menu.
     */
    private static String name = "";
    private static int option;

    private final Main main;
    private final SpriteBatch batch;
    private final PixelKit kit;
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
    private String message;
    private float time;

    public MenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.kit = kit;
        this.batch = kit.batch();
        this.message = message;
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
        if (Gdx.input.isKeyJustPressed(Keys.UP)) option = Math.floorMod(option - 1, OPTIONS.length);
        if (Gdx.input.isKeyJustPressed(Keys.DOWN)) option = Math.floorMod(option + 1, OPTIONS.length);
        if (Gdx.input.isKeyJustPressed(Keys.ENTER) || Gdx.input.isKeyJustPressed(Keys.NUMPAD_ENTER)) {
            if (name.isEmpty()) message = Text.get(Txt.MENU_NAME_REQUIRED);
            else if (option == 0) main.host(name);
            else main.join(name);
        }
        // Switching screens disposed this one: draw nothing more with it.
        if (main.getScreen() != this) return;

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        int size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        kit.beginScreen();
        int y = h / 2 + line * 4;
        kit.centered(Text.get(Txt.MENU_TITLE), TITLE, w, y, size * 2);
        y -= line * 2;
        boolean cursor = (int) (time / BLINK) % 2 == 0 && name.length() < PlayerNames.MAX;
        kit.centered(Text.get(Txt.MENU_NAME, name) + (cursor ? "_" : " "), Color.WHITE, w, y, size);
        y -= line * 2;
        for (int i = 0; i < OPTIONS.length; i++) {
            var label = Text.get(OPTIONS[i]);
            var text = i == option ? "> " + label + " <" : label;
            kit.centered(text, i == option ? TITLE : Color.WHITE, w, y, size);
            y -= line;
        }
        y -= line / 2;
        kit.centered(Text.get(Txt.MENU_HINT), DIM, w, y, size);
        if (message != null) kit.centered(message, ERROR, w, y - line * 2, size);
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
