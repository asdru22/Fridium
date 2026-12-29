package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * A menu screen: a title over a page of widgets, a hint of its keys and a message under them, all centred and scaled to
 * the window: as large as {@link #size} says, or smaller when the page needs it. A screen extends it and fills a new
 * {@link #page} whenever what it shows changes. The buttons, lists and keys made here act once the frame is drawn
 * ({@link UiStage#later}), so they may switch screens, and so may {@link #update}. Sizes are font pixels.
 */
public abstract class MenuStage extends ScreenAdapter {
    /**
     * Fewest window pixels per font pixel, unless the page needs even fewer to fit, and the window's shorter side in font
     * pixels past which they grow: 3 at the default 720x630 window.
     */
    private static final int MIN_SIZE = 2, SIDE = 210;
    /**
     * From the middle of the window up to the top of the title, which stays there whatever the page holds, and from the
     * top of the window down to that of a page which takes all of it.
     */
    private static final int TITLE_UP = 73, TOP = 5;
    /**
     * Between the parts of a menu, between buttons side by side, left free on either side of long texts, and under
     * the last part.
     */
    private static final int GAP = 8, BUTTON_GAP = 2, MARGIN = 6, BOTTOM = 3;

    protected final UiSkin skin;
    private final boolean full;
    private final UiStage stage;
    private final Table page = new Table();
    private final Label hint;
    /**
     * What the keys of the page do, by key code.
     */
    private final Map<Integer, Runnable> keys = new HashMap<>();
    private Supplier<String> message = () -> null;
    /**
     * The message as last shown, or null.
     */
    private String said;
    /**
     * Window pixels per font pixel, and what the page needed when they were last chosen, in font pixels.
     */
    private int size = MIN_SIZE;
    private float neededWidth, neededHeight;

    protected MenuStage(UiSkin skin, Txt title) {
        this(skin, title, false);
    }

    /**
     * One whose page takes the whole window if {@code full}, the title at its top and the hint at its bottom.
     * {@code title} is null for a page that has one of its own, and says itself what goes wrong: it gets no hint and no
     * message, whose lines are kept free otherwise.
     */
    protected MenuStage(UiSkin skin, Txt title, boolean full) {
        this.skin = skin;
        this.full = full;
        stage = new UiStage(skin, () -> size);
        hint = text("", skin.dim);
        var table = stage.table().top().padBottom(BOTTOM);
        table.defaults().space(full ? BUTTON_GAP : GAP);
        if (title != null) table.add(skin.heading(() -> Text.get(title))).row();
        var middle = table.add(page).growX();
        if (full) middle.expandY().top();
        middle.row();
        if (title != null) under(table);
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int key) {
                var action = keys.get(key);
                if (action == null) return false;
                skin.play(Sounds.UI_CLICK);
                stage.later(action);
                return true;
            }
        });
    }

    /**
     * The hint and the message, at the bottom of {@code table}.
     */
    private void under(Table table) {
        table.add(hint).growX().pad(0, MARGIN, 0, MARGIN).spaceBottom(0).row();
        table.add(text(() -> message.get(), skin.error)).growX().pad(0, MARGIN, 0, MARGIN).spaceTop(0);
    }

    private static int size() {
        return Math.max(MIN_SIZE, Math.min(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()) / SIDE);
    }

    /**
     * Called after each frame in which no button, list or key did anything, to follow what changes by itself. May switch
     * screens, last.
     */
    protected void update() {
    }

    /**
     * Shows under every page what {@code message} says went wrong, asked every frame, null for nothing.
     */
    protected final void message(Supplier<String> message) {
        this.message = message;
    }

    /**
     * Empties the page, forgets its keys and shows {@code hint}, with {@code args} in its places, null for none. Returns
     * the page, to add widgets to.
     */
    protected final Table page(Txt hint, Object... args) {
        keys.clear();
        page.clear();
        page.defaults().space(GAP);
        this.hint.setText(hint == null ? null : Text.get(hint, args));
        return page;
    }

    /**
     * Pressing {@code key} does {@code action} while this page shows.
     */
    protected final void key(int key, Runnable action) {
        keys.put(key, action);
    }

    /**
     * Pressing either ENTER does {@code action} while this page shows and no list has the keyboard.
     */
    protected final void enter(Runnable action) {
        key(Keys.ENTER, action);
        key(Keys.NUMPAD_ENTER, action);
    }

    /**
     * Shows {@code cover} over the whole menu until it is removed.
     */
    protected final void cover(Actor cover) {
        stage.cover(cover);
    }

    protected final PushButton button(Txt label, Runnable action) {
        return button(label, () -> true, action);
    }

    protected final PushButton button(Txt label, BooleanSupplier enabled, Runnable action) {
        return new PushButton(skin, label, enabled, action);
    }

    /**
     * {@code buttons} side by side, all as wide as the widest.
     */
    protected final Table buttons(PushButton... buttons) {
        var row = new Table();
        row.defaults().uniformX().fillX().space(BUTTON_GAP);
        for (var button : buttons) row.add(button);
        return row;
    }

    /**
     * A list of {@code labels} starting at row {@code selected}; {@code picked} gets the index of the row picked.
     */
    protected final ChoiceList list(List<String> labels, int selected, IntConsumer picked) {
        return new ChoiceList(skin, labels.stream().<Supplier<String>>map(label -> () -> label).toList(), selected, picked);
    }

    /**
     * A text that goes on in lines under it when it is too wide. Its cell must grow in width.
     */
    protected final Label text(String text, LabelStyle style) {
        return wrapped(new Label(text, style));
    }

    /**
     * A {@link #text(String, LabelStyle)} asked every frame, null for nothing.
     */
    protected final Label text(Supplier<String> text, LabelStyle style) {
        return wrapped(new LiveLabel(text, style));
    }

    private static Label wrapped(Label label) {
        label.setWrap(true);
        label.setAlignment(Align.center);
        return label;
    }

    @Override
    public void show() {
        stage.listen();
    }

    @Override
    public void hide() {
        stage.ignore();
    }

    @Override
    public void resize(int width, int height) {
        fit(width, height);
    }

    /**
     * Takes the largest size up to {@link #size()} at which all of the page fits the window; lists scroll, so they need
     * little.
     */
    private void fit(int width, int height) {
        var table = stage.table();
        size = size() + 1;
        do {
            size--;
            stage.resize(width, height);
            table.padTop(full ? TOP : Math.max(TOP, (int) table.getHeight() / 2 - TITLE_UP));
            table.validate();
            neededWidth = table.getMinWidth();
            neededHeight = table.getMinHeight();
        } while (size > 1 && (neededWidth > table.getWidth() || neededHeight > table.getHeight()));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Palette.BACKDROP);
        var table = stage.table();
        // What the page shows has changed, or how long its texts are.
        if (neededWidth != table.getMinWidth() || neededHeight != table.getMinHeight())
            fit(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        complain();
        // Nothing when a listener asked for something before.
        stage.later(this::update);
        // Last, as it may dispose this screen.
        stage.render(delta);
    }

    /**
     * Makes a new message heard: it says something went wrong.
     */
    private void complain() {
        var now = message.get();
        if (now != null && !now.equals(said)) skin.play(Sounds.UI_REFUSED);
        said = now;
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
