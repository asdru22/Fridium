package io.github.asdru22.fridium.systems.render.hud.window;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.hud.HeroPortrait;
import io.github.asdru22.fridium.ui.GamePixels;

/**
 * Client side: the hero idling on a backdrop like a cell's, {@code scale} font pixels per sprite pixel, in a border one
 * font pixel wide.
 */
final class PortraitActor extends Widget {
    private final GamePixels canvas;
    private final HeroPortrait portrait;
    private final int scale;
    private float time;

    PortraitActor(GamePixels canvas, HeroPortrait portrait, int scale) {
        this.canvas = canvas;
        this.portrait = portrait;
        this.scale = scale;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        validate();
        int x = (int) getX() + 1, y = (int) getY() + 1;
        canvas.framed(x, y, (int) getWidth() - 2, (int) getHeight() - 2, CellActor.BACK, Palette.OUTLINE);
        portrait.draw(batch, time, x, y, scale, Color.WHITE);
    }

    @Override
    public float getPrefWidth() {
        return HeroPortrait.WIDTH * scale + 2;
    }

    @Override
    public float getPrefHeight() {
        return HeroPortrait.HEIGHT * scale + 2;
    }
}
