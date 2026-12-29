package io.github.asdru22.fridium.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.ui.Widget;
import io.github.asdru22.fridium.systems.render.hud.HeroPortrait;

import java.util.List;

/**
 * Heroes idling side by side, each sprite pixel {@link #SCALE} font pixels wide, or less when they would not fit.
 */
final class Portraits extends Widget {
    private static final int SCALE = 2;
    /**
     * Font pixels between two of them.
     */
    private static final int GAP = 1;

    private final List<HeroPortrait> portraits;
    private float time;

    /**
     * At least one.
     */
    Portraits(List<HeroPortrait> portraits) {
        this.portraits = portraits;
    }

    @Override
    public void act(float delta) {
        super.act(delta);
        time += delta;
    }

    /**
     * Draws them tinted by the actor's colour, on its bottom edge.
     */
    @Override
    public void draw(Batch batch, float parentAlpha) {
        float shrink = Math.min(1, getWidth() / getPrefWidth()), step = (HeroPortrait.WIDTH * SCALE + GAP) * shrink;
        float x = getX() + Math.round((getWidth() - getPrefWidth() * shrink) / 2);
        for (var portrait : portraits) {
            portrait.draw(batch, time, x, getY(), SCALE * shrink, getColor());
            x += step;
        }
        batch.setColor(Color.WHITE);
    }

    @Override
    public float getPrefWidth() {
        return portraits.size() * (HeroPortrait.WIDTH * SCALE + GAP) - GAP;
    }

    @Override
    public float getMinWidth() {
        return 0;
    }

    @Override
    public float getPrefHeight() {
        return HeroPortrait.HEIGHT * SCALE;
    }
}
