package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Rectangle;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.AttackBarStyle;
import io.github.asdru22.fridium.client.BarTextStyle;
import io.github.asdru22.fridium.client.Binding;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Language;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.ArrayList;
import java.util.List;

/**
 * Client side: the options, covering the whole window, one {@link Page} at a time: over a game a pause page (resume,
 * options, quit game), then the options page (language, UI, keybinds), then the UI page (attack bar style, bar text style, reset)
 * or the keybinds page (a row per {@link Action} with its key, reset). Picking an action's row waits for the key or
 * button to bind it to; Escape gives up, except for {@link Action#BACK}, which it binds. Every change is saved at once.
 * The menu shows it through {@link io.github.asdru22.fridium.screens.OptionsScreen}, starting at the options page; a
 * game over itself, starting at the pause page. Only the menu's options page has a row to change the player's name,
 * which hands over to its owner's {@code rename}. {@link #back} steps up one page, closing from the first. Its owner calls
 * {@link #update} every frame and reads {@link #capturing} before that, so a key being bound means nothing else.
 */
public final class OptionsPanel {
    /**
     * Fewest screen pixels per font pixel.
     */
    private static final int MIN_SIZE = 2;
    /**
     * Lines kept free under the list, for the dots and why a rebind was refused.
     */
    private static final int BELOW = 3;
    /**
     * Font pixels from the bottom of the lines above and below the list to the dots in them.
     */
    private static final int DOTS = 4;

    private record Row(String label, Runnable pick) {
    }

    /**
     * One screen of the options; each knows its title and the page {@link #back} returns to.
     */
    private enum Page {
        PAUSE(Txt.OPTIONS_PAUSE),
        OPTIONS(Txt.OPTIONS_TITLE),
        UI(Txt.OPTIONS_UI),
        KEYBINDS(Txt.OPTIONS_KEYBINDS);

        final Txt title;

        Page(Txt title) {
            this.title = title;
        }
    }

    private final PixelKit kit;
    private final Settings settings;
    private final SettingsStore store;
    private final Controls controls;
    /**
     * Whether it is over a game, which it can leave.
     */
    private final boolean inGame;
    /**
     * Opens the name screen; null where the name may not change.
     */
    private final Runnable rename;
    private final Ui ui;
    private final Rectangle list = new Rectangle();
    /**
     * Which rows show of a page taller than the window, such as the keybinds.
     */
    private final RowScroll scroll = new RowScroll();
    private int size = MIN_SIZE;
    private boolean open, leaveAsked;
    private int selected;
    private Page page = Page.OPTIONS;
    /**
     * The action waiting for its new key, or null.
     */
    private Action capturing;
    /**
     * Why the last rebind was refused, or null.
     */
    private String clash;

    public OptionsPanel(PixelKit kit, Settings settings, SettingsStore store, Controls controls, RawInput input,
                        boolean inGame, Runnable rename) {
        this.kit = kit;
        this.settings = settings;
        this.store = store;
        this.controls = controls;
        this.inGame = inGame;
        this.rename = rename;
        ui = new Ui(input, Ui.Mouse.window(), new PixelPainter(kit, () -> 1, () -> size));
    }

    public void open() {
        open = true;
        show(inGame ? Page.PAUSE : Page.OPTIONS);
        capturing = null;
        clash = null;
        leaveAsked = false;
    }

    public void close() {
        open = false;
        capturing = null;
    }

    /**
     * Steps up one page, or closes from the first. Does nothing while a key is being bound.
     */
    public void back() {
        if (capturing != null) return;
        switch (page) {
            case UI, KEYBINDS -> show(Page.OPTIONS);
            case OPTIONS -> {
                if (inGame) show(Page.PAUSE);
                else close();
            }
            case PAUSE -> close();
        }
    }

    private void show(Page next) {
        page = next;
        selected = 0;
        clash = null;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean capturing() {
        return capturing != null;
    }

    /**
     * Whether the player picked "leave game".
     */
    public boolean leaveAsked() {
        return leaveAsked;
    }

    /**
     * Takes this frame's input and draws, while open. A page too long for the window follows the highlighted row and the mouse wheel, which the
     * {@link RawInput} it was given must hear.
     */
    public void update() {
        if (!open) return;
        // The press that is bound must not also act on a row.
        boolean waiting = capturing();
        if (waiting) capture();

        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        size = Math.max(MIN_SIZE, Math.min(w, h) / 210);
        int line = PixelFont.LINE * size;
        var rows = rows();
        var labels = rows.stream().map(Row::label).toList();
        int widest = labels.stream().mapToInt(label -> kit.font().width("> " + label + " <")).max().orElse(0) * size;
        int titleY = h - line * 2;
        int top = titleY - line;
        scroll.show(top / line - BELOW);
        int shown = scroll.shown(labels.size());
        list.set((w - widest) / 2f, top - shown * line, widest, shown * line);

        kit.beginScreen();
        kit.rect(Palette.PANEL, 1, 0, 0, w, h);
        kit.centered(Text.get(page.title), Palette.GOLD, w, titleY, size);
        ui.begin();
        Ui.Choice choice = null;
        // The binding row picked is among those shown, and nothing scrolls it away while it waits.
        if (waiting) ui.rows(list, labels.subList(scroll.first(), scroll.first() + shown), selected - scroll.first());
        else choice = ui.list(list, labels, selected, scroll);
        ui.end();
        // Dots above and below tell there are more rows.
        if (scroll.first() > 0) kit.centered("...", Color.WHITE, w, top + DOTS * size, size);
        if (scroll.first() + shown < labels.size())
            kit.centered("...", Color.WHITE, w, (int) list.y - line + DOTS * size, size);
        if (clash != null) kit.centered(clash, Palette.DENIED, w, (int) list.y - line * 2, size);
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);

        if (choice == null) return;
        selected = choice.selected();
        if (choice.picked()) rows.get(selected).pick().run();
    }

    private List<Row> rows() {
        return switch (page) {
            case PAUSE -> pauseRows();
            case OPTIONS -> optionsRows();
            case UI -> uiRows();
            case KEYBINDS -> keybindRows();
        };
    }

    private List<Row> pauseRows() {
        return List.of(
            new Row(Text.get(Txt.OPTIONS_RESUME), this::close),
            new Row(Text.get(Txt.OPTIONS_OPTIONS), () -> show(Page.OPTIONS)),
            new Row(Text.get(Txt.OPTIONS_LEAVE), () -> leaveAsked = true));
    }

    private List<Row> optionsRows() {
        var rows = new ArrayList<Row>();
        if (rename != null) rows.add(new Row(Text.get(Txt.MENU_NAME, settings.name), rename));
        rows.add(new Row(Text.get(Txt.OPTIONS_LANGUAGE, Text.get(settings.language.title())), () -> {
            var languages = Language.values();
            settings.language = languages[(settings.language.ordinal() + 1) % languages.length];
            Text.use(settings.language);
            save();
        }));
        rows.add(new Row(Text.get(Txt.OPTIONS_UI), () -> show(Page.UI)));
        rows.add(new Row(Text.get(Txt.OPTIONS_KEYBINDS), () -> show(Page.KEYBINDS)));
        rows.add(backRow());
        return rows;
    }

    private List<Row> uiRows() {
        return List.of(
            new Row(Text.get(Txt.OPTIONS_ATTACK_BAR, Text.get(settings.attackBar.title())), () -> {
                var styles = AttackBarStyle.values();
                settings.attackBar = styles[(settings.attackBar.ordinal() + 1) % styles.length];
                save();
            }),
            new Row(Text.get(Txt.OPTIONS_BAR_TEXT, Text.get(settings.barText.title())), () -> {
                var styles = BarTextStyle.values();
                settings.barText = styles[(settings.barText.ordinal() + 1) % styles.length];
                save();
            }),
            new Row(Text.get(Txt.OPTIONS_RESET), () -> {
                settings.attackBar = new Settings().attackBar;
                settings.barText = new Settings().barText;
                save();
            }),
            backRow());
    }

    private List<Row> keybindRows() {
        var rows = new ArrayList<Row>();
        for (var action : Action.values()) {
            var title = Text.get(action.title());
            var label = action == capturing ? Text.get(Txt.OPTIONS_PRESS, title)
                : Text.get(Txt.OPTIONS_BINDING, title, controls.label(action));
            rows.add(new Row(label, () -> {
                capturing = action;
                clash = null;
            }));
        }
        rows.add(new Row(Text.get(Txt.OPTIONS_RESET), () -> {
            controls.reset();
            save();
        }));
        rows.add(backRow());
        return rows;
    }

    private Row backRow() {
        return new Row(Text.get(Txt.OPTIONS_BACK), this::back);
    }

    private void capture() {
        var pressed = controls.pressed();
        if (pressed.isEmpty()) return;
        var action = capturing;
        capturing = null;
        var binding = pressed.get();
        if (action != Action.BACK && binding.equals(Binding.key(Keys.ESCAPE))) return;
        controls.rebind(action, binding).ifPresentOrElse(
            other -> clash = Text.get(Txt.OPTIONS_CLASH, binding.label(), Text.get(other.title())),
            this::save);
    }

    private void save() {
        clash = null;
        store.save(settings);
    }
}
