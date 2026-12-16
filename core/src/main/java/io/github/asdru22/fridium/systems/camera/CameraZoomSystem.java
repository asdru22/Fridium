package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.BooleanSupplier;

/**
 * Client side: zooms the world with the mouse wheel, one window pixel per game pixel a notch, so sprites stay crisp.
 * From the viewport's default in to {@link #MAX_ZOOM} times closer. The level is {@link Settings#zoom}. Add it before
 * {@link CameraSystem}, which snaps to the zoomed pixels.
 */
public final class CameraZoomSystem implements GameSystem {
    private static final int MAX_ZOOM = 3;

    private final Viewport viewport;
    private final RawInput input;
    private final Settings settings;
    private final Runnable save;
    /**
     * Whether the wheel belongs to something else, such as an open window.
     */
    private final BooleanSupplier blocked;
    /**
     * Wheel movement not yet a whole notch.
     */
    private float pending;

    public CameraZoomSystem(Viewport viewport, RawInput input, Settings settings, Runnable save,
                            BooleanSupplier blocked) {
        this.viewport = viewport;
        this.input = input;
        this.settings = settings;
        this.save = save;
        this.blocked = blocked;
    }

    @Override
    public void update(World world, float delta) {
        float base = Iso.viewportScale(viewport);
        int whole = Math.max(1, (int) base);
        int most = (MAX_ZOOM - 1) * whole;
        pending = blocked.getAsBoolean() ? 0 : pending + input.scrolled();
        int notches = (int) pending;
        if (notches != 0) {
            pending -= notches;
            // A saved level may be past what this window size allows: step from what is shown.
            int zoom = Math.max(0, Math.min(most, Math.min(most, settings.zoom) - notches));
            if (zoom != settings.zoom) {
                settings.zoom = zoom;
                save.run();
            }
        }
        int zoom = Math.min(most, settings.zoom);
        ((OrthographicCamera) viewport.getCamera()).zoom = zoom == 0 ? 1 : base / (whole + zoom);
    }
}
