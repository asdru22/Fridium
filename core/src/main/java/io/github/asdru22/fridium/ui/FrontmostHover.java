package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;

/**
 * Client side: picks, among the bodies under the cursor, the one drawn in front. Call {@link #reset} before a search,
 * then {@link #offer} every candidate: the last one accepted is the winner.
 */
public final class FrontmostHover {
    private final Pointer pointer;
    private final IsoView view;
    private final Vector2 screen = new Vector2();
    private float bestDepth;

    public FrontmostHover(Pointer pointer, IsoView view) {
        this.pointer = pointer;
        this.view = view;
    }

    public void reset() {
        bestDepth = Float.NEGATIVE_INFINITY;
    }

    /**
     * Whether the body standing at {@code pos} (tiles) is under the cursor and in front of every one accepted since
     * {@link #reset}.
     */
    public boolean offer(Vector3 pos) {
        view.toScreen(pos, screen);
        if (!Iso.onBody(pointer.world.x - screen.x, pointer.world.y - screen.y)) return false;
        float depth = view.depth(pos);
        if (depth <= bestDepth) return false;
        bestDepth = depth;
        return true;
    }

    /**
     * Where the last offered body is drawn, in the viewport's world.
     */
    public Vector2 screen() {
        return screen;
    }
}
