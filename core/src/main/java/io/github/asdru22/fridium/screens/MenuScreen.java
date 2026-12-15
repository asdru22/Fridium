package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;

import java.util.List;
import java.util.Locale;

/**
 * Picks how to play with the number keys: host a game on localhost, on the chosen map, or join one, as a Warrior or
 * an Archer; or build maps in creative mode. Left and right choose the map, from the built-in tutorial and those saved
 * in {@link MapFiles#FOLDER}. Shows why the last game ended, if it did, in red.
 */
public final class MenuScreen extends ScreenAdapter {
    private static final String[] OPTIONS = {
        "1 HOST AS WARRIOR", "2 HOST AS ARCHER", "3 JOIN AS WARRIOR", "4 JOIN AS ARCHER",
        "5 NEW MAP IN CREATIVE", "6 EDIT MAP IN CREATIVE"};
    private static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color ERROR = new Color(1f, 0.4f, 0.4f, 1f);
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window.
     */
    private static final int MIN_SIZE = 3;
    /**
     * The map last chosen, kept for the next menu.
     */
    private static String chosen = MapFiles.TUTORIAL;

    private final Main main;
    private final SpriteBatch batch;
    private final PixelFont font;
    private final PixelKit kit;
    private final String message;
    private final List<String> maps;
    private int map;

    public MenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.kit = kit;
        this.batch = kit.batch();
        this.font = kit.font();
        this.message = message;
        maps = MapFiles.names();
        map = Math.max(0, maps.indexOf(chosen));
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.LEFT)) map = Math.floorMod(map - 1, maps.size());
        if (Gdx.input.isKeyJustPressed(Keys.RIGHT)) map = Math.floorMod(map + 1, maps.size());
        chosen = maps.get(map);
        if (Gdx.input.isKeyJustPressed(Keys.NUM_1)) main.host(chosen, HeroClass.WARRIOR);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_2)) main.host(chosen, HeroClass.ARCHER);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_3)) main.join(HeroClass.WARRIOR);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_4)) main.join(HeroClass.ARCHER);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_5)) main.create(null);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_6)) main.create(chosen);
        // Switching screens disposed this one: draw nothing more with it.
        if (main.getScreen() != this) return;

        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        int size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        kit.beginScreen();
        int y = h / 2 + line * 5;
        text("FRIDIUM", TITLE, w, y, size * 2);
        y -= line * 2;
        for (var option : OPTIONS) {
            text(option, Color.WHITE, w, y, size);
            y -= line;
        }
        y -= line / 2;
        text("< MAP: " + chosen.toUpperCase(Locale.ROOT) + " >", TITLE, w, y, size);
        y -= line;
        text("LEFT / RIGHT TO CHOOSE", DIM, w, y, size);
        if (message != null) text(message.toUpperCase(Locale.ROOT), ERROR, w, y - line * 2, size);
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Draws {@code text} centered across a screen {@code w} pixels wide, with its baseline at {@code y}.
     */
    private void text(String text, Color color, int w, int y, int size) {
        batch.setColor(color);
        font.draw(batch, text, Math.round((w - font.width(text) * size) / 2f), y, size);
    }
}
