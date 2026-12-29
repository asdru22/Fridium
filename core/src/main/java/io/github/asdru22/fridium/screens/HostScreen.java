package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.Log;
import io.github.asdru22.fridium.server.save.GameSave;
import io.github.asdru22.fridium.server.save.SaveStore;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.MenuStage;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.io.UncheckedIOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.stream.Collectors;

/**
 * Where the host chooses what to host: a new game, or one of its saves, the last played first, each row naming its
 * heroes, where the party got to and when it was last played; more than fit the window scroll. Up and down and ENTER or
 * the mouse pick; Delete removes the highlighted save after a confirmation; ESC or Back goes back to the menu.
 */
public final class HostScreen extends MenuStage {
    private static final SimpleDateFormat DATE = new SimpleDateFormat("yyyy-MM-dd HH:mm");

    private final Navigator navigator;
    private final SaveStore store;
    private final String name;
    /**
     * Why the last deletion failed, or null; shown until another one is asked for.
     */
    private String failure;

    /**
     * Hosts as {@code name} what is chosen, among the saves in {@code store}.
     */
    public HostScreen(Navigator navigator, UiSkin skin, SaveStore store, String name) {
        super(skin, Txt.HOST_TITLE);
        this.navigator = navigator;
        this.store = store;
        this.name = name;
        message(() -> failure);
        choose(0);
    }

    /**
     * Shows the list, row {@code selected} highlighted: 0 is the new game, the saves follow.
     */
    private void choose(int selected) {
        var saves = store.list();
        var rows = new ArrayList<String>();
        rows.add(Text.get(Txt.HOST_NEW_GAME));
        for (var save : saves) rows.add(describe(save));
        var list = list(rows, selected, row -> navigator.host(name, row == 0 ? null : saves.get(row - 1)));
        Runnable delete = () -> {
            if (list.selected() > 0) confirm(saves.get(list.selected() - 1), list.selected());
            else skin.play(Sounds.UI_REFUSED);
        };
        Runnable back = () -> navigator.showMenu(null);
        var page = page(Txt.HOST_HINT);
        page.add(list).row();
        page.add(buttons(button(Txt.HOST_DELETE, () -> list.selected() > 0, delete), button(Txt.HOST_BACK, back)));
        key(Keys.FORWARD_DEL, delete);
        key(Keys.ESCAPE, back);
    }

    /**
     * Asks whether to delete {@code save}, listed at {@code row}.
     */
    private void confirm(GameSave save, int row) {
        failure = null;
        Runnable cancel = () -> choose(row);
        var page = page(null);
        page.add(text(Text.get(Txt.HOST_DELETE_CONFIRM), skin.plain)).growX().row();
        page.add(text(describe(save), skin.dim)).growX().row();
        page.add(buttons(button(Txt.HOST_DELETE, () -> delete(save, row)), button(Txt.HOST_CANCEL, cancel)));
        key(Keys.ESCAPE, cancel);
    }

    private void delete(GameSave save, int row) {
        try {
            store.delete(save.id);
        } catch (UncheckedIOException e) {
            Log.error("Saves", "Deleting save " + save.id + " failed", e);
            failure = Text.get(Txt.HOST_DELETE_FAILED);
        }
        choose(row);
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
