package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.utils.ActorGestureListener;

/**
 * Client side: shows the part of a {@link TreeActor} there is room for, moved by dragging it or by the wheel over it. It
 * starts at the top, in the middle.
 */
final class TreePane extends ScrollPane {
    /**
     * Font pixels a press moves before it is a drag and no longer a click, and what one wheel notch scrolls.
     */
    private static final int SLACK = 3, WHEEL_STEP = 16;
    private boolean placed;

    TreePane(TreeActor tree) {
        super(tree);
        setSmoothScrolling(false);
        setOverscroll(false, false);
        // No sliding on after a drag.
        setFlingTime(0);
    }

    @Override
    protected ActorGestureListener getFlickScrollListener() {
        var listener = super.getFlickScrollListener();
        listener.getGestureDetector().setTapSquareSize(SLACK);
        return listener;
    }

    @Override
    protected float getMouseWheelY() {
        return WHEEL_STEP;
    }

    @Override
    public void layout() {
        super.layout();
        if (placed) return;
        placed = true;
        setScrollPercentX(0.5f);
        updateVisualScroll();
    }

    /**
     * Font pixels from the pane's left edge to the tree's, negative once it is moved left.
     */
    int treeX() {
        return ((TreeActor) getActor()).left() - (int) getVisualScrollX();
    }
}
