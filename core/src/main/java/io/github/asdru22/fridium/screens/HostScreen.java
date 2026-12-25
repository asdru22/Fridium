package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.io.UncheckedIOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Where the host chooses what to host: a new game, or one of its saves, the last played first, each row naming its
 * heroes, where the party got to and when it was last played; more than fit the window scroll. Up and down and ENTER or the mouse pick; Delete removes
 * the highlighted save after a confirmation; ESC or Back goes back to the menu.
 */
public final class HostScreen extends ScreenAdapter {
    private static final SimpleDateFormat DATE = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    /**
     * Lines under the list, for the buttons, the hint and why a deletion failed.
     */
    private static final int BELOW = 4;

    private final Main main;
    private final SaveStore store;
    private final String name;
    private final MenuPage page;
    private final Rectangle first = new Rectangle(), second = new Rectangle();
    private List<GameSave> saves;
    /**
     * Highlighted row: 0 is the new game, the saves follow.
     */
    private int selected;
    /**
     * The save waiting for the player to confirm its deletion, or null.
     */
    private GameSave deleting;
    /**
     * Why the last deletion failed, or null; shown until the next one is tried.
     */
    private String failure;

    /**
     * Hosts as {@code name} what is chosen, among the saves in {@code store}.
     */
    public HostScreen(Main main, PixelKit kit, SaveStore store, String name) {
        this.main = main;
        this.store = store;
        this.name = name;
        saves = store.list();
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
        int y = page.begin(Text.get(Txt.HOST_TITLE), 5);
        page.ui().begin();
        Runnable after = deleting != null ? confirm(y) : choose(y);
        page.ui().end();
        page.end();
        // Last, as hosting or going back disposes this screen.
        if (after != null) after.run();
    }

    /**
     * The list and its buttons; what was chosen, to run once drawing ends, or null.
     */
    private Runnable choose(int y) {
        int line = page.line();
        var labels = new ArrayList<String>();
        labels.add(Text.get(Txt.HOST_NEW_GAME));
        for (var save : saves) labels.add(describe(save));
        var choice = page.list(labels, y, selected, BELOW);
        selected = choice.selected();
        y -= line * page.listed(labels.size()) + line;
        buttons(y);
        boolean delete = page.ui().button(first, Txt.HOST_DELETE, selected > 0)
            || selected > 0 && Gdx.input.isKeyJustPressed(Keys.FORWARD_DEL);
        boolean back = page.ui().button(second, Txt.HOST_BACK, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        page.centered(Text.get(Txt.HOST_HINT), MenuPage.DIM, y - line * 2);
        if (failure != null) page.centered(failure, MenuPage.ERROR, y - line * 3);
        if (delete) deleting = saves.get(selected - 1);
        if (back) return () -> main.showMenu(null);
        if (!choice.picked()) return null;
        var save = selected == 0 ? null : saves.get(selected - 1);
        return () -> main.host(name, save);
    }

    /**
     * Asks whether to delete {@link #deleting}; what to run once drawing ends, or null.
     */
    private Runnable confirm(int y) {
        int line = page.line();
        y = page.wrapped(Text.get(Txt.HOST_DELETE_CONFIRM), Color.WHITE, y);
        page.centered(describe(deleting), MenuPage.DIM, y);
        y -= line * 2;
        buttons(y);
        boolean yes = page.ui().button(first, Txt.HOST_DELETE, true);
        boolean no = page.ui().button(second, Txt.HOST_CANCEL, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        if (yes) {
            failure = null;
            try {
                store.delete(deleting.id);
            } catch (UncheckedIOException e) {
                Log.error("Saves", "Deleting save " + deleting.id + " failed", e);
                failure = Text.get(Txt.HOST_DELETE_FAILED);
            }
            saves = store.list();
            selected = Math.min(selected, saves.size());
            deleting = null;
        } else if (no) deleting = null;
        return null;
    }

    /**
     * Places the two buttons side by side, centred, their tops at {@code y} plus a little.
     */
    private void buttons(int y) {
        int w = page.width(), size = page.size();
        int width = page.buttonWidth(Txt.HOST_DELETE, Txt.HOST_BACK, Txt.HOST_CANCEL), height = page.line(), gap = 4 * size;
        first.set(w / 2f - gap / 2f - width, y - height / 2f, width, height);
        second.set(w / 2f + gap / 2f, y - height / 2f, width, height);
    }

    /**
     * One row: each hero's player, class and level, where the party got to and when it was last played.
     */
    private static String describe(GameSave save) {
        var heroes = Arrays.stream(save.heroes)
            .map(hero -> Text.get(Txt.HOST_HERO, hero.name, Text.hero(hero.sheet.hero), hero.sheet.level))
            .collect(Collectors.joining(", "));
        var where = save.room == null ? Text.get(Txt.HOST_IN_LOBBY) : Text.get(Txt.HOST_DEPTH, save.room.depth);
        return Text.get(Txt.HOST_SAVE, heroes, where, DATE.format(new Date(save.played)));
    }
}
