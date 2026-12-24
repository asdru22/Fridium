package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.level.MapFiles;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.ArrayList;
import java.util.List;

/**
 * The menu of creative mode: a list of "new map" and one row per map to edit, from the built-in test room and those
 * saved in {@link MapFiles#FOLDER}, the lobby among them, picked with up and down and ENTER or the mouse. 1 also builds
 * a new map and 2 edits the last one chosen. Shows why the editor closed, if it did for a reason, in red.
 */
public final class CreativeMenuScreen extends ScreenAdapter {
    /**
     * The map last chosen, kept for the next menu.
     */
    private static String chosen = MapFiles.LOBBY;

    /**
     * Lines under the list, for the hint and why the editor closed.
     */
    private static final int BELOW = 3;

    private final Main main;
    private final String message;
    private final List<String> maps;
    private final MenuPage page;
    /**
     * Highlighted row: 0 is the new map, the maps follow.
     */
    private int selected;

    public CreativeMenuScreen(Main main, PixelKit kit, String message) {
        this.main = main;
        this.message = message;
        maps = MapFiles.names();
        selected = maps.indexOf(chosen) + 1;
        page = new MenuPage(kit);
    }

    @Override
    public void show() {
        page.show();
    }

    @Override
    public void hide() {
        page.hide();
    }

    @Override
    public void render(float delta) {
        int y = page.begin(Text.get(Txt.CREATIVE_TITLE), 4);
        int line = page.line();
        var labels = new ArrayList<String>();
        labels.add(Text.get(Txt.CREATIVE_NEW_MAP));
        labels.addAll(maps);
        page.ui().begin();
        var choice = page.list(labels, y, selected, BELOW);
        page.ui().end();
        selected = choice.selected();
        if (selected > 0) chosen = maps.get(selected - 1);
        y -= line * page.listed(labels.size()) + line / 2;
        page.centered(Text.get(Txt.CREATIVE_HINT), MenuPage.DIM, y);
        if (message != null) page.centered(message, MenuPage.ERROR, y - line * 2);
        page.end();

        // Last, as opening the editor disposes this screen.
        if (Gdx.input.isKeyJustPressed(Keys.NUM_1) || choice.picked() && selected == 0) main.create(null);
        else if (Gdx.input.isKeyJustPressed(Keys.NUM_2) || choice.picked()) main.create(chosen);
    }
}
