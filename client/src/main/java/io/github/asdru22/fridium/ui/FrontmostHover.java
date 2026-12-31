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
        return offer(pos, view.depth(pos), 1);
    }

    /**
     * As {@link #offer(Vector3)}, for a body drawn {@code size} times as large as its sprite.
     */
    public boolean offerSized(Vector3 pos, float size) {
        return offer(pos, view.depth(pos), size);
    }

    /**
     * As {@link #offer(Vector3)}, ranked by {@code depth} instead of the position's own: the depth it is drawn at, as
     * {@link io.github.asdru22.fridium.components.render.DrawDepthComponent} holds, so what looks in front wins.
     */
    public boolean offer(Vector3 pos, float depth) {
        return offer(pos, depth, 1);
    }

    private boolean offer(Vector3 pos, float depth, float size) {
        view.toScreen(pos, screen);
        if (!Iso.onBody(pointer.world.x - screen.x, pointer.world.y - screen.y, size)) return false;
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
