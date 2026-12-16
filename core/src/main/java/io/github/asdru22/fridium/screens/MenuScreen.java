package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.net.PlayerNames;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;

import java.util.Arrays;

/**
 * The first screen of a multiplayer game: the player types a name, then hosts a game on localhost or joins one, chosen
 * with up and down and ENTER or the mouse. Hosting first chooses a new or saved game ({@link HostScreen}); both lead
 * to the {@link RoomScreen}; a third option opens the {@link OptionsScreen}. Shows why the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
    private static final Txt[] OPTIONS = {Txt.MENU_HOST_GAME, Txt.MENU_JOIN_GAME, Txt.MENU_OPTIONS};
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
    private final Ui ui;
    private final Rectangle options = new Rectangle();
    private int size = MIN_SIZE;
    private String message;
    private float time;

    public MenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.kit = kit;
        this.batch = kit.batch();
        this.message = message;
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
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
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        kit.beginScreen();
        int y = h / 2 + line * 4;
        kit.centered(Text.get(Txt.MENU_TITLE), TITLE, w, y, size * 2);
        y -= line * 2;
        boolean cursor = (int) (time / BLINK) % 2 == 0 && name.length() < PlayerNames.MAX;
        kit.centered(Text.get(Txt.MENU_NAME, name) + (cursor ? "_" : " "), Color.WHITE, w, y, size);
        y -= line * 2;
        var rows = Arrays.stream(OPTIONS).map(Text::get).toList();
        int widest = rows.stream().mapToInt(row -> kit.font().width("> " + row + " <")).max().orElse(0) * size;
        // The first row's text baseline is at y.
        options.set((w - widest) / 2f, y - 2 * size - (rows.size() - 1) * line, widest, rows.size() * line);
        ui.begin();
        var choice = ui.list(options, rows, option);
        ui.end();
        option = choice.selected();
        y -= line * rows.size();
        y -= line / 2;
        kit.centered(Text.get(Txt.MENU_HINT), DIM, w, y, size);
        if (message != null) kit.centered(message, ERROR, w, y - line * 2, size);
        batch.end();
        batch.setColor(Color.WHITE);
        // Last, as every option disposes this screen.
        if (choice.picked()) start();
    }

    private void start() {
        if (OPTIONS[option] == Txt.MENU_OPTIONS) main.options();
        else if (name.isEmpty()) message = Text.get(Txt.MENU_NAME_REQUIRED);
        else if (option == 0) main.chooseGame(name);
        else main.join(name);
    }
}
