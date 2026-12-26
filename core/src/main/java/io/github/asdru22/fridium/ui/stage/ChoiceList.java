package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.WidgetGroup;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.sounds.Sounds;
import io.github.asdru22.fridium.systems.render.PixelFont;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.Supplier;

/**
 * Rows of text of which one is highlighted ({@link Highlight}). Up and down move the highlight, and so does moving the
 * mouse over a row; ENTER or a click picks. Left and right change
 * the highlighted row where its owner takes them ({@link #adjusted}). A row too wide goes on in lines under it. When not all rows fit they scroll,
 * by the highlight and the wheel, and dots above and below tell there are more. Takes the wheel as it comes on a stage,
 * and the keyboard if nothing there has it. A pick acts once the frame is drawn ({@link UiStage#later}).
 * Another row highlighted and a pick are heard.
 */
public final class ChoiceList extends WidgetGroup {
    private static final int LINE = PixelFont.LINE;
    private static final String LEFT = "> ", RIGHT = " <", MORE = "...";

    private final UiSkin skin;
    private final Highlight highlight;
    private final IntConsumer picked;
    /**
     * Null while left and right do nothing.
     */
    private Adjuster adjuster;
    private final Table rows = new Table();
    private final ScrollPane pane = new ScrollPane(rows) {
        @Override
        protected float getMouseWheelY() {
            return LINE;
        }
    };

    /**
     * A row per text of {@code labels}, asked every frame, row {@code selected} highlighted; {@code picked} gets the
     * index of the row picked. There must be a row.
     */
    public ChoiceList(UiSkin skin, List<Supplier<String>> labels, int selected, IntConsumer picked) {
        this.skin = skin;
        this.picked = picked;
        highlight = new Highlight(labels.size(), selected);
        for (int i = 0; i < labels.size(); i++) rows.add(new Row(labels.get(i), i)).growX().row();
        pane.setFlickScroll(false);
        pane.setSmoothScrolling(false);
        pane.setOverscroll(false, false);
        pane.setScrollingDisabled(true, false);
        // After the pane's own listener, so the rows have moved.
        pane.addListener(new InputListener() {
            @Override
            public boolean scrolled(InputEvent event, float x, float y, float amountX, float amountY) {
                heard(ChoiceList.this::keepInView);
                return true;
            }
        });
        addListener(new InputListener() {
            @Override
            public boolean keyDown(InputEvent event, int key) {
                switch (key) {
                    case Keys.UP -> step(-1);
                    case Keys.DOWN -> step(1);
                    case Keys.LEFT -> {
                        return adjust(-1);
                    }
                    case Keys.RIGHT -> {
                        return adjust(1);
                    }
                    case Keys.ENTER, Keys.NUMPAD_ENTER -> pick(selected());
                    default -> {
                        return false;
                    }
                }
                return true;
            }
        });
        setTransform(false);
        addActor(pane);
    }

    /**
     * Hands left and right to {@code adjuster}, with the row highlighted. Returns this.
     */
    public ChoiceList adjusted(Adjuster adjuster) {
        this.adjuster = adjuster;
        return this;
    }

    private boolean adjust(int by) {
        if (adjuster == null) return false;
        int row = selected();
        UiStage.later(this, () -> adjuster.adjust(row, by));
        return true;
    }

    /**
     * Index of the highlighted row.
     */
    public int selected() {
        return highlight.row();
    }

    private void pick(int row) {
        skin.play(Sounds.UI_CLICK);
        UiStage.later(this, () -> picked.accept(row));
    }

    private void step(int by) {
        heard(() -> highlight.step(by));
        follow();
    }

    /**
     * Does {@code move}, with a sound if it leaves another row highlighted.
     */
    private void heard(Runnable move) {
        int before = selected();
        move.run();
        if (selected() != before) skin.play(Sounds.UI_MOVE);
    }

    /**
     * Scrolls as far as showing the highlighted row takes.
     */
    private void follow() {
        var row = rows.getChild(selected());
        // It takes the top edge for y, whatever its documentation says.
        pane.scrollTo(0, row.getTop(), row.getWidth(), row.getHeight());
    }

    /**
     * Highlights the nearest of the rows that show whole.
     */
    private void keepInView() {
        float top = rows.getHeight() - pane.getScrollY(), bottom = top - pane.getHeight();
        int first = 0, last = rows.getChildren().size - 1;
        while (first < last && rows.getChild(first).getTop() > top) first++;
        while (last > 0 && rows.getChild(last).getY() < bottom) last--;
        highlight.keepWithin(first, last);
    }

    @Override
    protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage == null) return;
        if (stage.getKeyboardFocus() == null) stage.setKeyboardFocus(this);
        stage.setScrollFocus(pane);
    }

    @Override
    public void layout() {
        int lines = (int) getHeight() / LINE;
        // Whole lines only, and one each for the dots above and below.
        boolean cut = rows.getPrefHeight() > lines * LINE;
        int shown = LINE * (cut ? Math.max(1, lines - 2) : lines);
        pane.setBounds(0, getHeight() - (cut ? LINE : 0) - shown, getWidth(), shown);
        pane.validate();
        follow();
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        super.draw(batch, parentAlpha);
        if (pane.getScrollY() > 0) more(pane.getTop(), parentAlpha);
        if (pane.getScrollY() < pane.getMaxY()) more(pane.getY() - LINE, parentAlpha);
    }

    /**
     * Draws the dots in the line whose bottom is at {@code y}.
     */
    private void more(float y, float alpha) {
        float x = getX() + (int) (getWidth() - textWidth(MORE)) / 2;
        text(MORE, x, getY() + y + (LINE - PixelFont.HEIGHT) / 2, Palette.DIM, alpha);
    }

    private void text(String text, float x, float y, Color color, float alpha) {
        var batch = skin.kit().batch();
        batch.setColor(color.r, color.g, color.b, color.a * alpha);
        skin.kit().font().draw(batch, text, x, y, 1);
    }

    /**
     * A mark and the font pixel between it and the text.
     */
    private int markWidth() {
        return textWidth(LEFT) + 1;
    }

    private int textWidth(String text) {
        return skin.kit().font().width(text);
    }

    /**
     * What the widest row needs with its marks to stay on one line.
     */
    @Override
    public float getPrefWidth() {
        int widest = 0;
        for (var row : rows.getChildren()) widest = Math.max(widest, textWidth(((Row) row).getText().toString()));
        // One more, as libGDX may count the space after the last letter.
        return widest + 1 + 2 * markWidth();
    }

    @Override
    public float getPrefHeight() {
        return rows.getPrefHeight();
    }

    @Override
    public float getMinWidth() {
        return 0;
    }

    /**
     * One line and the dots.
     */
    @Override
    public float getMinHeight() {
        return Math.min(getPrefHeight(), 3 * LINE);
    }

    /**
     * What left and right do to a row.
     */
    @FunctionalInterface
    public interface Adjuster {
        /**
         * {@code by} is -1 for left and 1 for right.
         */
        void adjust(int row, int by);
    }

    private final class Row extends Label {
        private final Supplier<String> label;
        private final int index;

        Row(Supplier<String> label, int index) {
            super(label.get(), skin.plain);
            this.label = label;
            this.index = index;
            setWrap(true);
            setAlignment(Align.center);
            var click = new ClickListener() {
                @Override
                public boolean mouseMoved(InputEvent event, float x, float y) {
                    heard(() -> highlight.point(index));
                    return true;
                }

                @Override
                public boolean touchDown(InputEvent event, float x, float y, int pointer, int button) {
                    if (!super.touchDown(event, x, y, pointer, button)) return false;
                    heard(() -> highlight.point(index));
                    return true;
                }

                @Override
                public void clicked(InputEvent event, float x, float y) {
                    pick(index);
                }
            };
            // Else a press let go over the next row still picks this one.
            click.setTapSquareSize(0);
            addListener(click);
        }

        @Override
        public void act(float delta) {
            super.act(delta);
            setText(label.get());
        }

        @Override
        public void draw(Batch batch, float parentAlpha) {
            boolean highlighted = index == selected();
            setColor(highlighted ? Palette.GOLD : Color.WHITE);
            super.draw(batch, parentAlpha);
            if (highlighted) marks(parentAlpha);
        }

        /**
         * Draws the marks on either side of the text, unless it leaves no room for them.
         */
        private void marks(float alpha) {
            int text = (int) getGlyphLayout().width, mark = markWidth();
            if (text + 2 * mark > getWidth()) return;
            float left = getX() + Math.round((getWidth() - text) / 2), y = getY() + (int) (getHeight() - PixelFont.HEIGHT) / 2;
            text(LEFT, left - mark, y, Palette.GOLD, alpha);
            text(RIGHT, left + text + 1, y, Palette.GOLD, alpha);
        }
    }
}
