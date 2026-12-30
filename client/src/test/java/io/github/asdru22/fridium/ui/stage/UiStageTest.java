package io.github.asdru22.fridium.ui.stage;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.utils.viewport.ScreenViewport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Who gets the mouse wheel, on a stage nothing is drawn of.
 */
class UiStageTest {
    private static final int HEIGHT = 100;

    private final Application app = Gdx.app;
    private final Graphics graphics = Gdx.graphics;
    private final Input input = Gdx.input;
    private final Files files = Gdx.files;
    private int mouseX, mouseY;
    private UiStage stage;
    private ScrollPane left, right;

    @BeforeEach
    void open() {
        Gdx.graphics = fake(Graphics.class);
        // Without these no Table and no ScrollPane can be made.
        Gdx.files = fake(Files.class);
        Gdx.app = fake(Application.class);
        Gdx.input = (Input) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Input.class},
            (proxy, method, args) -> method.getName().equals("getX") ? mouseX
                : method.getName().equals("getY") ? mouseY : nothing(method.getReturnType()));
        stage = new UiStage(new Plain(), fake(Batch.class), () -> 1);
        left = pane(0);
        right = pane(100);
    }

    @AfterEach
    void close() {
        Gdx.graphics = graphics;
        Gdx.input = input;
        Gdx.files = files;
        Gdx.app = app;
    }

    /**
     * A viewport of one unit per pixel that needs neither a window nor libGDX's native code.
     */
    private static final class Plain extends ScreenViewport {
        @Override
        public void update(int width, int height, boolean centerCamera) {
        }

        @Override
        public Vector2 unproject(Vector2 at) {
            return at.set(at.x, HEIGHT - 1 - at.y);
        }
    }

    /**
     * A {@code type} whose methods do nothing and return 0 or null.
     */
    private static <T> T fake(Class<T> type) {
        return type.cast(Proxy.newProxyInstance(UiStageTest.class.getClassLoader(), new Class<?>[]{type},
            (proxy, method, args) -> nothing(method.getReturnType())));
    }

    private static Object nothing(Class<?> type) {
        if (type == boolean.class) return false;
        if (type == int.class) return 0;
        return type == float.class ? 0f : null;
    }

    /**
     * A list 80 wide at {@code x} on the stage's floor, half as tall as what is in it.
     */
    private ScrollPane pane(int x) {
        var page = new Actor();
        page.setSize(80, 160);
        var pane = new ScrollPane(page);
        pane.setSmoothScrolling(false);
        pane.setBounds(x, 0, 80, 80);
        stage.addActor(pane);
        pane.validate();
        return pane;
    }

    /**
     * Turns the wheel a notch with the mouse at {@code x}, {@code y} up from the stage's floor.
     */
    private boolean wheel(int x, int y) {
        mouseX = x;
        mouseY = HEIGHT - 1 - y;
        return stage.scrolled(0, 1);
    }

    @Test
    void theWheelMovesTheListUnderTheMouseNotTheOneClickedLast() {
        stage.setScrollFocus(left);
        assertTrue(wheel(140, 40));
        assertEquals(0, left.getScrollY());
        assertTrue(right.getScrollY() > 0);
        assertSame(left, stage.getScrollFocus(), "as before");
    }

    @Test
    void awayFromEveryListItMovesTheOneWithTheFocus() {
        stage.setScrollFocus(left);
        assertTrue(wheel(140, 95));
        assertTrue(left.getScrollY() > 0);

        // A button or a label, which has no use for the wheel.
        var label = new Actor();
        label.setBounds(100, 85, 80, 15);
        label.setTouchable(Touchable.enabled);
        stage.addActor(label);
        float before = left.getScrollY();
        assertTrue(wheel(140, 95));
        assertTrue(left.getScrollY() > before);
        assertEquals(0, right.getScrollY());
    }

    @Test
    void withNoFocusOnlyAListUnderTheMouseMoves() {
        assertFalse(wheel(140, 95));
        assertTrue(wheel(40, 40));
        assertTrue(left.getScrollY() > 0);
        assertNull(stage.getScrollFocus());
    }
}
