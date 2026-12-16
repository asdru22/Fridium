package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.client.RawInput;
import io.github.asdru22.fridium.client.Settings;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.function.BooleanSupplier;

/**
 * Client side: what the mouse wheel does over the world, the one place its notches are counted. A notch turns the
 * {@link IsoView} a quarter turn, up being {@link io.github.asdru22.fridium.client.Action#TURN_RIGHT}'s way. With Alt
 * held it zooms instead, one window pixel per game pixel a notch, so sprites stay crisp, from the viewport's default in
 * to {@link #MAX_ZOOM} times closer. The level is {@link Settings#zoom}. Add it before {@link CameraSystem}, which
 * snaps to the zoomed pixels.
 */
public final class CameraWheelSystem implements GameSystem {
    private static final int MAX_ZOOM = 3;

    private final Viewport viewport;
    private final IsoView view;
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

    public CameraWheelSystem(Viewport viewport, IsoView view, RawInput input, Settings settings, Runnable save,
                             BooleanSupplier blocked) {
        this.viewport = viewport;
        this.view = view;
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
            if (input.altDown()) zoom(notches, most);
            else view.turn(-notches);
        }
        int zoom = Math.min(most, settings.zoom);
        ((OrthographicCamera) viewport.getCamera()).zoom = zoom == 0 ? 1 : base / (whole + zoom);
    }

    private void zoom(int notches, int most) {
        // A saved level may be past what this window size allows: step from what is shown.
        int zoom = Math.max(0, Math.min(most, Math.min(most, settings.zoom) - notches));
        if (zoom != settings.zoom) {
            settings.zoom = zoom;
            save.run();
        }
    }
}
