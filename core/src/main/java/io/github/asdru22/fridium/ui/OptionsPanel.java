package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.scenes.scene2d.Event;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.audio.Volume;
import io.github.asdru22.fridium.client.Action;
import io.github.asdru22.fridium.client.AttackBarStyle;
import io.github.asdru22.fridium.client.BarTextStyle;
import io.github.asdru22.fridium.client.Controls;
import io.github.asdru22.fridium.client.GameWindow;
import io.github.asdru22.fridium.client.Rebind;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.client.SettingsStore;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.text.Language;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import io.github.asdru22.fridium.ui.stage.ChoiceList;
import io.github.asdru22.fridium.ui.stage.LiveLabel;
import io.github.asdru22.fridium.ui.stage.UiSkin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Client side: the options, one {@link Page} at a time, a title over a {@link ChoiceList}: over a game a pause page
 * (resume, options, quit game), then the options page (language, fullscreen, sound, UI, keybinds), then
 * the sound page (volume of effects and music, reset; left and right change them, a click only makes them louder), the UI page (attack bar style, bar
 * text style, reset) or the keybinds page (a row per {@link Action} with its key, in two columns by
 * {@link Action.Category}, reset and back under them). Picking an action's row starts a
 * {@link Rebind}, during which no key or click means anything else. Every change is saved at once. The menu shows it
 * through {@link io.github.asdru22.fridium.screens.OptionsScreen}, starting at the options page; a game over itself,
 * starting at the pause page. Only the menu's options page has a row to change the player's name, which hands over to its
 * owner's {@code rename}. {@link #back} steps up one page, closing from the first. Empty while closed, so it can stay on
 * its stage.
 */
public final class OptionsPanel extends Table {
    /**
     * Font pixels between the title, the list and why a rebind was refused, and left free on either side of the latter.
     */
    private static final int GAP = 4, MARGIN = 6;
    /**
     * The categories of actions in each column of the keybinds page, top to bottom.
     */
    private static final List<List<Action.Category>> KEY_COLUMNS = List.of(
        List.of(Action.Category.MOVEMENT, Action.Category.COMBAT),
        List.of(Action.Category.ITEMS, Action.Category.OTHER));

    /**
     * {@code adjust} gets -1 for left and 1 for right.
     */
    private record Row(Supplier<String> label, Runnable pick, IntConsumer adjust) {
        Row(Supplier<String> label, Runnable pick) {
            this(label, pick, by -> {
            });
        }
    }

    /**
     * One screen of the options; each knows its title and the page {@link #back} returns to.
     */
    private enum Page {
        PAUSE(Txt.OPTIONS_PAUSE),
        OPTIONS(Txt.OPTIONS_TITLE),
        SOUND(Txt.OPTIONS_SOUND),
        UI(Txt.OPTIONS_UI),
        KEYBINDS(Txt.OPTIONS_KEYBINDS);

        final Txt title;

        Page(Txt title) {
            this.title = title;
        }
    }

    private final UiSkin skin;
    private final Settings settings;
    private final SettingsStore store;
    private final Controls controls;
    private final GameWindow window;
    private final Rebind rebind;
    /**
     * Whether it is over a game, which it can leave.
     */
    private final boolean inGame;
    /**
     * Opens the name screen; null where the name may not change.
     */
    private final Runnable rename;
    /**
     * Run when it closes.
     */
    private final Runnable closed;
    private boolean open, leaveAsked;
    private Page page = Page.OPTIONS;

    public OptionsPanel(UiSkin skin, Settings settings, SettingsStore store, Controls controls,
                        GameWindow window, boolean inGame, Runnable rename, Runnable closed) {
        this.skin = skin;
        this.settings = settings;
        this.store = store;
        this.controls = controls;
        this.window = window;
        this.inGame = inGame;
        this.rename = rename;
        this.closed = closed;
        rebind = new Rebind(controls, this::save);
        top();
        // The press that is bound must not also act on a row, or step back.
        addCaptureListener(this::withhold);
    }

    /**
     * Keeps every press from the rows and from whoever listens around this panel while a key is being bound. Releases
     * pass, as a row held down waits for its own.
     */
    private boolean withhold(Event event) {
        if (!rebind.waiting() || !(event instanceof InputEvent input)) return false;
        switch (input.getType()) {
            case keyDown, keyTyped, touchDown, scrolled, mouseMoved -> event.cancel();
            default -> {
            }
        }
        return event.isCancelled();
    }

    public void open() {
        // In the menu it is a page like the others, and the row picked was heard.
        if (inGame) skin.play(Sounds.UI_OPEN);
        open = true;
        leaveAsked = false;
        show(inGame ? Page.PAUSE : Page.OPTIONS);
    }

    private void close() {
        if (inGame) skin.play(Sounds.UI_CLOSE);
        open = false;
        rebind.reset();
        clearChildren();
        closed.run();
    }

    /**
     * Steps up one page, or closes from the first. Does nothing while a key is being bound.
     */
    public void back() {
        if (capturing()) return;
        switch (page) {
            case SOUND, UI, KEYBINDS -> show(Page.OPTIONS);
            case OPTIONS -> {
                if (inGame) show(Page.PAUSE);
                else close();
            }
            case PAUSE -> close();
        }
    }

    private void show(Page next) {
        page = next;
        rebind.reset();
        clearChildren();
        var rows = rows();
        add(skin.heading(() -> Text.get(next.title))).spaceBottom(GAP).row();
        var list = new ChoiceList(skin, rows.stream().map(Row::label).toList(), 0, row -> {
            // A row pressed before the wait and let go during it.
            if (!capturing()) rows.get(row).pick().run();
        }).adjusted((row, by) -> {
            if (!capturing()) rows.get(row).adjust().accept(by);
        });
        if (page == Page.KEYBINDS) list.columns(keyColumns());
        add(list).growX().row();
        var clash = new LiveLabel(this::clash, skin.error);
        clash.setWrap(true);
        clash.setAlignment(Align.center);
        // Its line is kept free, so the list does not jump when it shows.
        add(clash).growX().minHeight(PixelFont.LINE).pad(0, MARGIN, 0, MARGIN).spaceTop(GAP);
    }

    public boolean isOpen() {
        return open;
    }

    /**
     * Whether a key is being bound, so it means nothing else. Ask before this frame's {@link #act}, which binds it.
     */
    public boolean capturing() {
        return rebind.waiting();
    }

    /**
     * Whether the player picked "leave game".
     */
    public boolean leaveAsked() {
        return leaveAsked;
    }

    @Override
    public void act(float delta) {
        // Rows picked act after the frame, so the press that starts a rebind is over by the time this looks for one.
        rebind.update();
        super.act(delta);
    }

    /**
     * Why the last rebind was refused, or null.
     */
    private String clash() {
        return rebind.clash()
            .map(clash -> Text.get(Txt.OPTIONS_CLASH, clash.binding().label(), Text.get(clash.owner().title())))
            .orElse(null);
    }

    private List<Row> rows() {
        return switch (page) {
            case PAUSE -> pauseRows();
            case OPTIONS -> optionsRows();
            case SOUND -> soundRows();
            case UI -> uiRows();
            case KEYBINDS -> keybindRows();
        };
    }

    private List<Row> pauseRows() {
        return List.of(
            new Row(() -> Text.get(Txt.OPTIONS_RESUME), this::close),
            new Row(() -> Text.get(Txt.OPTIONS_OPTIONS), () -> show(Page.OPTIONS)),
            new Row(() -> Text.get(Txt.OPTIONS_LEAVE), () -> leaveAsked = true));
    }

    private List<Row> optionsRows() {
        var rows = new ArrayList<Row>();
        if (rename != null) rows.add(new Row(() -> Text.get(Txt.MENU_NAME, settings.name), rename));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_LANGUAGE, Text.get(settings.language.title())), () -> {
            var languages = Language.values();
            settings.language = languages[(settings.language.ordinal() + 1) % languages.length];
            Text.use(settings.language);
            save();
        }));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_FULLSCREEN,
            Text.get(window.fullscreen() ? Txt.OPTIONS_ON : Txt.OPTIONS_OFF)), () -> {
            window.toggle();
            save();
        }));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_SOUND), () -> show(Page.SOUND)));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_UI), () -> show(Page.UI)));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_KEYBINDS), () -> show(Page.KEYBINDS)));
        rows.add(backRow());
        return rows;
    }

    private List<Row> soundRows() {
        return List.of(
            new Row(() -> Text.get(Txt.OPTIONS_EFFECTS, settings.effects.percent()),
                () -> effects(settings.effects.next()), by -> effects(settings.effects.louder(by))),
            new Row(() -> Text.get(Txt.OPTIONS_MUSIC, settings.music.percent()),
                () -> music(settings.music.next()), by -> music(settings.music.louder(by))),
            new Row(() -> Text.get(Txt.OPTIONS_RESET), () -> {
                music(new Settings().music);
                effects(new Settings().effects);
            }),
            backRow());
    }

    /**
     * Sets how loud sound effects are and plays one, to hear it.
     */
    private void effects(Volume volume) {
        settings.effects = volume;
        save();
        skin.play(Sounds.COMBAT_HIT);
    }

    private void music(Volume volume) {
        settings.music = volume;
        save();
    }

    private List<Row> uiRows() {
        return List.of(
            new Row(() -> Text.get(Txt.OPTIONS_ATTACK_BAR, Text.get(settings.attackBar.title())), () -> {
                var styles = AttackBarStyle.values();
                settings.attackBar = styles[(settings.attackBar.ordinal() + 1) % styles.length];
                save();
            }),
            new Row(() -> Text.get(Txt.OPTIONS_BAR_TEXT, Text.get(settings.barText.title())), () -> {
                var styles = BarTextStyle.values();
                settings.barText = styles[(settings.barText.ordinal() + 1) % styles.length];
                save();
            }),
            new Row(() -> Text.get(Txt.OPTIONS_RESET), () -> {
                settings.attackBar = new Settings().attackBar;
                settings.barText = new Settings().barText;
                save();
            }),
            backRow());
    }

    private List<Row> keybindRows() {
        var rows = new ArrayList<Row>();
        // In the order the columns show them.
        for (var column : KEY_COLUMNS)
            for (var category : column)
                for (var action : actions(category))
                    rows.add(new Row(() -> binding(action), () -> rebind.start(action)));
        rows.add(new Row(() -> Text.get(Txt.OPTIONS_RESET), () -> {
            controls.reset();
            rebind.reset();
            save();
        }));
        rows.add(backRow());
        return rows;
    }

    private List<List<ChoiceList.Section>> keyColumns() {
        return KEY_COLUMNS.stream().map(column -> column.stream()
            .map(category -> new ChoiceList.Section(() -> Text.get(category.title()), actions(category).size()))
            .toList()).toList();
    }

    private static List<Action> actions(Action.Category category) {
        return Arrays.stream(Action.values()).filter(action -> action.category() == category).toList();
    }

    /**
     * {@code action} and its key, or that it waits for one.
     */
    private String binding(Action action) {
        var title = Text.get(action.title());
        return rebind.waitsFor(action) ? Text.get(Txt.OPTIONS_PRESS, title)
            : Text.get(Txt.OPTIONS_BINDING, title, controls.label(action));
    }

    private Row backRow() {
        return new Row(() -> Text.get(Txt.OPTIONS_BACK), this::back);
    }

    private void save() {
        store.save(settings);
    }
}
