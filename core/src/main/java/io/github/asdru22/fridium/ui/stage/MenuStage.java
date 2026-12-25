package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * A menu screen: a title over a page of widgets, a hint of its keys and a message under them, all centred and scaled to
 * the window. A screen extends it and fills a new {@link #page} whenever what it shows changes. The buttons, lists and
 * keys made here act once the frame is drawn ({@link UiStage#later}), so they may switch screens. Sizes are font pixels.
 */
public abstract class MenuStage extends ScreenAdapter {
    /**
     * Window pixels per font pixel at the default 720x630 window, and the window's shorter side in font pixels past which
     * they grow.
     */
    private static final int MIN_SIZE = 3, SIDE = 210;
    /**
     * From the middle of the window up to the top of the title, which stays there whatever the page holds.
     */
    private static final int TITLE_UP = 73;
    /**
     * Between the parts of a menu, between buttons side by side, left free on either side of long texts, and under
     * the last part.
     */
    private static final int GAP = 8, BUTTON_GAP = 2, MARGIN = 6, BOTTOM = 3;

    protected final UiSkin skin;
    private final UiStage stage;
    private final Table page = new Table();
    private final Label hint;
    /**
     * What the keys of the page do, by key code.
     */
    private final Map<Integer, Runnable> keys = new HashMap<>();
    private Supplier<String> message = () -> null;

    protected MenuStage(UiSkin skin, Txt title) {
        this.skin = skin;
        stage = new UiStage(skin, MenuStage::size);
        var heading = new Label(Text.get(title), skin.title);
        heading.setFontScale(2);
        hint = text("", skin.dim);
        var table = stage.table().top().padBottom(BOTTOM);
        table.defaults().space(GAP);
        table.add(heading).row();
        table.add(page).growX().row();
        table.add(hint).growX().pad(0, MARGIN, 0, MARGIN).spaceBottom(0).row();
        table.add(wrapped(new LiveLabel(() -> message.get(), skin.error))).growX().pad(0, MARGIN, 0, MARGIN).spaceTop(0);
        stage.addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int key) {
                var action = keys.get(key);
                if (action != null) stage.later(action);
                return action != null;
            }
        });
    }

    private static int size() {
        return Math.max(MIN_SIZE, Math.min(Gdx.graphics.getWidth(), Gdx.graphics.getHeight()) / SIDE);
    }

    /**
     * Shows under every page what {@code message} says went wrong, asked every frame, null for nothing.
     */
    protected final void message(Supplier<String> message) {
        this.message = message;
    }

    /**
     * Empties the page, forgets its keys and shows {@code hint}, null for none. Returns the page, to add widgets to.
     */
    protected final Table page(Txt hint) {
        keys.clear();
        page.clear();
        page.defaults().space(GAP);
        this.hint.setText(hint == null ? null : Text.get(hint));
        return page;
    }

    /**
     * Pressing {@code key} does {@code action} while this page shows.
     */
    protected final void key(int key, Runnable action) {
        keys.put(key, action);
    }

    protected final PushButton button(Txt label, Runnable action) {
        return button(label, () -> true, action);
    }

    protected final PushButton button(Txt label, BooleanSupplier enabled, Runnable action) {
        return new PushButton(skin, label, enabled, () -> stage.later(action));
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
        return new ChoiceList(skin, labels, selected, row -> stage.later(() -> picked.accept(row)));
    }

    /**
     * A text that goes on in lines under it when it is too wide. Its cell must grow in width.
     */
    protected final Label text(String text, LabelStyle style) {
        return wrapped(new Label(text, style));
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
        stage.resize(width, height);
        var table = stage.table();
        table.padTop(Math.max(GAP, (int) table.getHeight() / 2 - TITLE_UP));
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(Palette.BACKDROP);
        // Last, as it may dispose this screen.
        stage.render(delta);
    }

    @Override
    public void dispose() {
        stage.dispose();
    }
}
