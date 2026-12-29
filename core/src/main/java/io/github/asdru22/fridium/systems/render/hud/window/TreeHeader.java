package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;

/**
 * Client side: the strip of a {@link TreeLook} that stays above its {@link TreePane} and moves only sideways with it. As
 * wide as the pane.
 */
final class TreeHeader extends Widget {
    private final TreeLook look;
    private final TreePane pane;

    TreeHeader(TreeLook look, TreePane pane) {
        this.look = look;
        this.pane = pane;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        // It asks the pane, laid out after it.
        pane.validate();
        batch.flush();
        if (!clipBegin()) return;
        look.drawHeader((int) getX() + pane.treeX(), (int) getTop());
        batch.flush();
        clipEnd();
    }

    @Override
    public float getMinWidth() {
        return 0;
    }

    @Override
    public float getPrefHeight() {
        return look.headerHeight();
    }
}
