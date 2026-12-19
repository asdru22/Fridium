package io.github.asdru22.fridium.screens;

import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Main;
import io.github.asdru22.fridium.editor.Editor;
import io.github.asdru22.fridium.editor.EditorMap;
import io.github.asdru22.fridium.entities.ClientSprites;
import io.github.asdru22.fridium.net.HeroClass;
import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * Creative mode: builds a map block by block and marks where heroes, mobs, chests and items appear, then saves it as
 * JSON for hosting. The {@link Editor} does the work; this screen feeds it the window's input. ESC goes back to the
 * menu, asking twice when there are unsaved changes. P plays the map as it is as a paladin, without saving it; P or
 * ESC in that game comes back here.
 */
public final class CreativeScreen extends ScreenAdapter {
    private final Main main;
    private final ExtendViewport viewport = new ExtendViewport(240, 210, new OrthographicCamera());
    private final Editor editor;
    private final Vector3 mouse = new Vector3();
    private final InputAdapter typing = new InputAdapter() {
        @Override
        public boolean keyTyped(char character) {
            // Backspace and Enter arrive as characters too: keyDown handles them.
            return character >= ' ' && editor.type(character);
        }

        @Override
        public boolean keyDown(int keycode) {
            if (!editor.prompting()) return false;
            if (keycode == Keys.BACKSPACE) editor.erase();
            else if (keycode == Keys.ENTER || keycode == Keys.NUMPAD_ENTER) editor.confirm();
            return true;
        }

        @Override
        public boolean scrolled(float amountX, float amountY) {
            editor.scroll(amountY, Gdx.input.getX(), Gdx.graphics.getHeight() - 1 - Gdx.input.getY());
            return true;
        }
    };
    /**
     * Whether ESC was pressed once with unsaved changes, so the next one leaves.
     */
    private boolean leaveArmed;

    /**
     * Edits {@code map}, saved before as {@code name}, or a new map when {@code name} is null.
     */
    public CreativeScreen(Main main, PixelKit kit, ClientSprites sprites, EditorMap map, String name) {
        this.main = main;
        editor = new Editor(kit, sprites, map, name);
    }

    /**
     * Shows {@code message} over the editor, such as why a game played from here ended.
     */
    public void say(String message) {
        editor.say(message);
    }

    @Override
    public void show() {
        Gdx.input.setInputProcessor(typing);
    }

    @Override
    public void hide() {
        if (Gdx.input.getInputProcessor() == typing) Gdx.input.setInputProcessor(null);
    }

    @Override
    public void render(float delta) {
        if (Gdx.input.isKeyJustPressed(Keys.ESCAPE) && !editor.back()) {
            if (!editor.dirty() || leaveArmed) {
                main.showMenu(null);
                return;
            }
            leaveArmed = true;
            editor.say(Text.get(Txt.EDITOR_UNSAVED));
        }
        boolean ctrl = Gdx.input.isKeyPressed(Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Keys.CONTROL_RIGHT);
        if (!editor.prompting()) keys(delta, ctrl);

        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY(), 0));
        int windowY = Gdx.graphics.getHeight() - 1 - Gdx.input.getY();
        editor.update(delta, viewport, mouse.x, mouse.y, Gdx.input.getX(), windowY, Gdx.input.getDeltaX(),
            Gdx.input.getDeltaY(), buttons());
        ScreenUtils.clear(.14f, .15f, .2f, 1f);
        editor.draw(viewport);
    }

    private void keys(float delta, boolean ctrl) {
        if (Gdx.input.isKeyJustPressed(Keys.CONTROL_LEFT) || Gdx.input.isKeyJustPressed(Keys.CONTROL_RIGHT))
            editor.pick();
        if (ctrl && Gdx.input.isKeyJustPressed(Keys.S)) {
            editor.prompt();
            return;
        }
        if (ctrl && Gdx.input.isKeyJustPressed(Keys.Z)) editor.undo();
        if (Gdx.input.isKeyJustPressed(Keys.Q)) editor.turn(-1);
        if (Gdx.input.isKeyJustPressed(Keys.E)) editor.turn(1);
        if (Gdx.input.isKeyJustPressed(Keys.R)) editor.turnPlacing();
        if (Gdx.input.isKeyJustPressed(Keys.I)) editor.toggleGrid();
        if (Gdx.input.isKeyJustPressed(Keys.P)) {
            var level = editor.playable();
            if (level != null) main.playFromCreative(this, level, HeroClass.PALADIN);
            return;
        }
        if (Gdx.input.isKeyJustPressed(Keys.TAB)) {
            boolean shift = Gdx.input.isKeyPressed(Keys.SHIFT_LEFT) || Gdx.input.isKeyPressed(Keys.SHIFT_RIGHT);
            editor.cycle(shift ? -1 : 1);
        }
        for (int i = 0; i < 9; i++) if (Gdx.input.isKeyJustPressed(Keys.NUM_1 + i)) editor.select(i);
        if (ctrl) return;
        var pan = new Vector2();
        if (Gdx.input.isKeyPressed(Keys.W) || Gdx.input.isKeyPressed(Keys.UP)) pan.y += 1;
        if (Gdx.input.isKeyPressed(Keys.S) || Gdx.input.isKeyPressed(Keys.DOWN)) pan.y -= 1;
        if (Gdx.input.isKeyPressed(Keys.A) || Gdx.input.isKeyPressed(Keys.LEFT)) pan.x -= 1;
        if (Gdx.input.isKeyPressed(Keys.D) || Gdx.input.isKeyPressed(Keys.RIGHT)) pan.x += 1;
        if (!pan.isZero()) editor.pan(pan.nor().scl(delta));
    }

    private Editor.Buttons buttons() {
        return new Editor.Buttons(
            Gdx.input.isButtonPressed(Buttons.LEFT), Gdx.input.isButtonJustPressed(Buttons.LEFT),
            Gdx.input.isButtonPressed(Buttons.RIGHT), Gdx.input.isButtonJustPressed(Buttons.RIGHT),
            Gdx.input.isButtonPressed(Buttons.MIDDLE));
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height);
        editor.resize(viewport);
    }

    @Override
    public void dispose() {
        hide();
        editor.dispose();
    }
}
