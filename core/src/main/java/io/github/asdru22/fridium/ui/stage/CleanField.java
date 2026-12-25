package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.UIUtils;
import com.badlogic.gdx.utils.Align;

import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/**
 * Where the player types one short text, such as its name, which is always as {@code clean} makes it: what may not be in
 * it never shows. Pasting replaces the whole text. Takes the keyboard as it comes on a stage; ENTER and ESC are left to
 * the screen.
 */
public final class CleanField extends TextField {
    /**
     * Font pixels, enough for a name of twelve wide letters.
     */
    private static final int WIDTH = 112;

    private final UnaryOperator<String> clean;
    private final Consumer<String> changed;

    /**
     * Starts with {@code text}, already clean. {@code clean} may add characters too, but cleaning the start of a text must
     * give the start of the cleaned text. {@code changed} gets the text whenever the player changed it.
     */
    public CleanField(UiSkin skin, String text, UnaryOperator<String> clean, Consumer<String> changed) {
        super(text, skin.field);
        this.clean = clean;
        this.changed = changed;
        setAlignment(Align.center);
        setCursorPosition(text.length());
        addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                clean();
            }
        });
    }

    /**
     * Cleans what was just typed. The cursor stays after the same characters.
     */
    private void clean() {
        cursor = clean.apply(text.substring(0, Math.min(cursor, text.length()))).length();
        text = clean.apply(text);
        changed.accept(text);
    }

    /**
     * Replaces the text with what the clipboard holds.
     */
    public void paste() {
        var pasted = Gdx.app.getClipboard().getContents();
        setText(clean.apply(pasted == null ? "" : pasted));
        setCursorPosition(text.length());
        changed.accept(text);
    }

    @Override
    protected InputListener createInputListener() {
        return new TextFieldClickListener() {
            @Override
            public boolean keyDown(InputEvent event, int key) {
                if (!(UIUtils.ctrl() && key == Keys.V || UIUtils.shift() && key == Keys.INSERT))
                    return super.keyDown(event, key);
                paste();
                return true;
            }
        };
    }

    @Override
    protected void setStage(Stage stage) {
        super.setStage(stage);
        if (stage != null) stage.setKeyboardFocus(this);
    }

    /**
     * Draws it in the empty column between two letters, where libGDX draws it over the letter next to it.
     */
    @Override
    protected void drawCursor(Drawable cursorPatch, Batch batch, BitmapFont font, float x, float y) {
        super.drawCursor(cursorPatch, batch, font, cursor == text.length() ? x + 1 : x - 1, y);
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }
}
