package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.client.GdxRawInput;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.PixelPainter;
import io.github.asdru22.fridium.ui.Ui;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Where the host chooses what to host: a new game, or one of its saves, the last played first, each row naming its
 * heroes, where the party got to and when it was last played. Up and down and ENTER or the mouse pick; Delete removes
 * the highlighted save after a confirmation; ESC or Back goes back to the menu.
 */
public final class HostScreen extends ScreenAdapter {
    private static final Color TITLE = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color DIM = new Color(0.75f, 0.76f, 0.85f, 1f);
    /**
     * Screen pixels per font pixel at the default 720x630 window.
     */
    private static final int MIN_SIZE = 3;
    private static final SimpleDateFormat DATE = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final Main main;
    private final SpriteBatch batch;
    private final PixelKit kit;
    private final SaveStore store;
    private final String name;
    private final Ui ui;
    private final Rectangle rows = new Rectangle();
    private final Rectangle first = new Rectangle(), second = new Rectangle();
    private List<GameSave> saves;
    private int size = MIN_SIZE;
    /**
     * Highlighted row: 0 is the new game, the saves follow.
     */
    private int selected;
    /**
     * The save waiting for the player to confirm its deletion, or null.
     */
    private GameSave deleting;

    /**
     * Hosts as {@code name} what is chosen, among the saves in {@code store}.
     */
    public HostScreen(Main main, PixelKit kit, SaveStore store, String name) {
        this.main = main;
        this.kit = kit;
        this.batch = kit.batch();
        this.store = store;
        this.name = name;
        saves = store.list();
        ui = new Ui(new GdxRawInput(), Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = (PixelFont.HEIGHT + 4) * size;
        kit.beginScreen();
        int y = h / 2 + line * 5;
        kit.centered(Text.get(Txt.HOST_TITLE), TITLE, w, y, size * 2);
        y -= line * 2;
        ui.begin();
        Runnable after = deleting != null ? confirm(w, y, line) : choose(w, y, line);
        ui.end();
        batch.end();
        batch.setColor(Color.WHITE);
        // Last, as hosting or going back disposes this screen.
        if (after != null) after.run();
    }

    /**
     * The list and its buttons; what was chosen, to run once drawing ends, or null.
     */
    private Runnable choose(int w, int y, int line) {
        var labels = new ArrayList<String>();
        labels.add(Text.get(Txt.HOST_NEW_GAME));
        for (var save : saves) labels.add(describe(save));
        int widest = labels.stream().mapToInt(row -> kit.font().width("> " + row + " <")).max().orElse(0) * size;
        // The first row's text baseline is at y.
        rows.set((w - widest) / 2f, y - 2 * size - (labels.size() - 1) * line, widest, labels.size() * line);
        var choice = ui.list(rows, labels, selected);
        selected = choice.selected();
        y -= line * labels.size() + line;
        buttons(w, y, line);
        boolean delete = ui.button(first, Txt.HOST_DELETE, selected > 0)
            || selected > 0 && Gdx.input.isKeyJustPressed(Keys.FORWARD_DEL);
        boolean back = ui.button(second, Txt.HOST_BACK, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        kit.centered(Text.get(Txt.HOST_HINT), DIM, w, y - line * 2, size);
        if (delete) deleting = saves.get(selected - 1);
        if (back) return () -> main.showMenu(null);
        if (!choice.picked()) return null;
        var save = selected == 0 ? null : saves.get(selected - 1);
        return () -> main.host(name, save);
    }

    /**
     * Asks whether to delete {@link #deleting}; what to run once drawing ends, or null.
     */
    private Runnable confirm(int w, int y, int line) {
        kit.centered(Text.get(Txt.HOST_DELETE_CONFIRM), Color.WHITE, w, y, size);
        kit.centered(describe(deleting), DIM, w, y - line, size);
        y -= line * 3;
        buttons(w, y, line);
        boolean yes = ui.button(first, Txt.HOST_DELETE, true);
        boolean no = ui.button(second, Txt.HOST_CANCEL, true) || Gdx.input.isKeyJustPressed(Keys.ESCAPE);
        if (yes) {
            store.delete(deleting.id);
            saves = store.list();
            selected = Math.min(selected, saves.size());
            deleting = null;
        } else if (no) deleting = null;
        return null;
    }

    /**
     * Places the two buttons side by side, centred, their tops at {@code y} plus a little.
     */
    private void buttons(int w, int y, int line) {
        int width = 40 * size, height = line, gap = 4 * size;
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
        var where = save.level == null ? Text.get(Txt.HOST_IN_LOBBY) : save.level;
        return Text.get(Txt.HOST_SAVE, heroes, where, DATE.format(new Date(save.played)));
    }
}
