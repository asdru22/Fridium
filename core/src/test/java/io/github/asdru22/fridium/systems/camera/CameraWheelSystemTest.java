package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.Input.Keys;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CameraWheelSystemTest {
    private final ScriptedRawInput raw = new ScriptedRawInput();
    private final Settings settings = new Settings();
    private final ExtendViewport viewport = new ExtendViewport(240, 210, new OrthographicCamera());
    private final World world = new World();
    private final IsoView view = new IsoView(0, 0);
    private boolean windowOpen;

    CameraWheelSystemTest() {
        // The default 720x630 window, 3 screen pixels per game pixel; update() would need GL.
        viewport.setWorldSize(240, 210);
        viewport.setScreenBounds(0, 0, 720, 630);
        world.addSystem(new CameraWheelSystem(viewport, view, raw, settings, () -> {
        }, () -> windowOpen));
    }

    /**
     * Turns the wheel by {@code notches} for one frame and returns the screen pixels per game pixel after it.
     */
    private float scroll(float notches) {
        raw.scroll(notches);
        world.update(1 / 60f);
        raw.nextFrame();
        return Iso.scale(viewport);
    }

    @Test
    void altWheelZoomsInWholePixelsWithinLimits() {
        raw.press(Keys.ALT_LEFT);
        assertEquals(4, scroll(-1), 0.001f);
        assertEquals(9, scroll(-20), 0.001f);
        assertEquals(8, scroll(1), 0.001f);
        assertEquals(3, scroll(20), 0.001f);
        assertEquals(3, Iso.uiScale(viewport));
        assertEquals(0, quarters());
    }

    @Test
    void wheelAloneTurnsTheViewAndLeavesZoom() {
        assertEquals(3, scroll(-1), 0.001f);
        assertEquals(1, quarters());
        scroll(2);
        assertEquals(3, quarters());
        scroll(0.5f);
        assertEquals(3, quarters());
        scroll(0.5f);
        assertEquals(2, quarters());
        assertEquals(0, settings.zoom);
    }

    /**
     * The view's quarter turns once any turn under way has ended.
     */
    private int quarters() {
        view.update(1);
        return view.quarters();
    }

    @Test
    void anOpenWindowKeepsTheWheel() {
        windowOpen = true;
        assertEquals(3, scroll(-1), 0.001f);
        assertEquals(0, settings.zoom);
        assertEquals(0, quarters());
    }
}
