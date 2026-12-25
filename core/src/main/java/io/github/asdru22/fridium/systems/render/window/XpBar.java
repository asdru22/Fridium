package io.github.asdru22.fridium.systems.render.window;

import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.ui.stage.UiSkin;

/**
 * Client side: a wide bar of the hero's XP towards the next level, in a border one font pixel wide.
 */
final class XpBar extends Widget {
    private static final int WIDTH = 162, HEIGHT = 6;

    private final PixelKit kit;
    private final ProgressViewComponent progress;

    XpBar(UiSkin skin, ProgressViewComponent progress) {
        kit = skin.kit();
        this.progress = progress;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        float width = getWidth() - 2, height = getHeight() - 2;
        kit.rect(Palette.OUTLINE, parentAlpha, getX(), getY(), getWidth(), getHeight());
        kit.rect(Palette.XP_EMPTY, parentAlpha, getX() + 1, getY() + 1, width, height);
        kit.rect(Palette.XP_FILL, parentAlpha, getX() + 1, getY() + 1, Math.round(width * progress.fraction()), height);
    }

    @Override
    public float getPrefWidth() {
        return WIDTH;
    }

    @Override
    public float getMinWidth() {
        return 0;
    }

    @Override
    public float getPrefHeight() {
        return HEIGHT;
    }
}
