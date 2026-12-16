package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.ScriptedRawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CameraZoomSystemTest {
    private final ScriptedRawInput raw = new ScriptedRawInput();
    private final Settings settings = new Settings();
    private final ExtendViewport viewport = new ExtendViewport(240, 210, new OrthographicCamera());
    private final World world = new World();
    private boolean windowOpen;

    CameraZoomSystemTest() {
        // The default 720x630 window, 3 screen pixels per game pixel; update() would need GL.
        viewport.setWorldSize(240, 210);
        viewport.setScreenBounds(0, 0, 720, 630);
        world.addSystem(new CameraZoomSystem(viewport, raw, settings, () -> {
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
    void wheelZoomsInWholePixelsWithinLimits() {
        assertEquals(4, scroll(-1), 0.001f);
        assertEquals(9, scroll(-20), 0.001f);
        assertEquals(8, scroll(1), 0.001f);
        assertEquals(3, scroll(20), 0.001f);
        assertEquals(3, Iso.uiScale(viewport));
    }

    @Test
    void anOpenWindowKeepsTheWheel() {
        windowOpen = true;
        assertEquals(3, scroll(-1), 0.001f);
        assertEquals(0, settings.zoom);
    }
}
