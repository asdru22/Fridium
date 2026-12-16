package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;

/**
 * Client side: where the mouse is this frame, read once by {@link io.github.asdru22.fridium.systems.input.PointerSystem}
 * at the start of the client chain, so aiming, hovering and every window agree on one position. Held by
 * {@link io.github.asdru22.fridium.screens.GameScreen}, not by an entity, so it stays when the own hero dies.
 */
public final class Pointer {
    /**
     * The mouse in the viewport's world: the unturned screen space sprites are drawn in, before {@code IsoView} turns
     * anything back into tiles. Read before the camera moves this frame.
     */
    public final Vector3 world = new Vector3();
    private float screenX, screenY;
    private int scale = 1;

    /**
     * Reads the mouse from {@code Gdx.input} and unprojects it through {@code viewport}.
     */
    public void update(Viewport viewport) {
        screenX = Gdx.input.getX();
        screenY = Gdx.graphics.getHeight() - Gdx.input.getY();
        scale = Iso.uiScale(viewport);
        viewport.unproject(world.set(Gdx.input.getX(), Gdx.input.getY(), 0));
    }

    /**
     * Window pixels from the left edge.
     */
    public float screenX() {
        return screenX;
    }

    /**
     * Window pixels from the bottom edge.
     */
    public float screenY() {
        return screenY;
    }

    /**
     * Screen pixels per game pixel for HUD and windows, {@link Iso#uiScale}.
     */
    public int scale() {
        return scale;
    }

    /**
     * The mouse in HUD game pixels ({@link #screenX} / {@link #scale}), origin at the window's bottom-left corner.
     */
    public float uiX() {
        return screenX / scale;
    }

    public float uiY() {
        return screenY / scale;
    }
}
