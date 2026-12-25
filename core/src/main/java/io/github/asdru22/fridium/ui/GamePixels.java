package io.github.asdru22.fridium.ui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import io.github.asdru22.fridium.systems.render.PixelKit;

/**
 * Client side: draws HUD and windows in game pixels, at the whole-number {@link Pointer#scale}, origin at the window's
 * bottom-left corner, and tells whether the mouse is over a rectangle. Every window draws through it, so the
 * rectangle, frame and text rules live here only. Call between {@link PixelKit#beginScreen} and the batch's end, or
 * {@link #onStage} from an actor's {@code draw}.
 */
public final class GamePixels {
    private final PixelKit kit;
    private final Pointer pointer;
    private final boolean onStage;

    public GamePixels(PixelKit kit, Pointer pointer) {
        this(kit, pointer, false);
    }

    private GamePixels(PixelKit kit, Pointer pointer, boolean onStage) {
        this.kit = kit;
        this.pointer = pointer;
        this.onStage = onStage;
    }

    /**
     * The same for actors of the {@link io.github.asdru22.fridium.ui.stage.UiStage} over the game, whose batch counts in
     * game pixels already.
     */
    public GamePixels onStage() {
        return new GamePixels(kit, pointer, true);
    }

    public PixelKit kit() {
        return kit;
    }

    /**
     * Screen pixels per game pixel this frame.
     */
    public int scale() {
        return pointer.scale();
    }

    /**
     * Units of the batch per game pixel, for what is drawn straight through {@link #kit}.
     */
    public int unit() {
        return onStage ? 1 : scale();
    }

    /**
     * The window's size in whole game pixels.
     */
    public int width() {
        return Gdx.graphics.getWidth() / scale();
    }

    public int height() {
        return Gdx.graphics.getHeight() / scale();
    }

    public float mouseX() {
        return pointer.uiX();
    }

    public float mouseY() {
        return pointer.uiY();
    }

    /**
     * Whether the mouse is inside the rectangle.
     */
    public boolean over(int x, int y, int w, int h) {
        float mx = mouseX(), my = mouseY();
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /**
     * Fills a rectangle with {@code c}.
     */
    public void fill(Color c, int x, int y, int w, int h) {
        int s = unit();
        kit.rect(c, 1, x * s, y * s, w * s, h * s);
    }

    /**
     * {@code inside} with a one game pixel border of {@code border} around it.
     */
    public void framed(int x, int y, int w, int h, Color inside, Color border) {
        fill(border, x - 1, y - 1, w + 2, h + 2);
        fill(inside, x, y, w, h);
    }

    /**
     * Runs {@code drawing}, showing only what of it falls inside the rectangle. Not {@link #onStage}, where actors clip.
     */
    public void clipped(int x, int y, int w, int h, Runnable drawing) {
        int s = scale();
        kit.batch().flush();
        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
        HdpiUtils.glScissor(x * s, y * s, w * s, h * s);
        drawing.run();
        kit.batch().flush();
        Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
    }

    /**
     * Shadowed text with its baseline-left corner at (x, baseline).
     */
    public void text(String text, int x, int baseline, Color color) {
        int s = unit();
        kit.text(text, x * s, baseline * s, s, color, 1);
    }

    /**
     * Shadowed text centered on {@code centerX}.
     */
    public void center(String text, int centerX, int baseline, Color color) {
        text(text, centerX - kit.font().width(text) / 2, baseline, color);
    }

    /**
     * {@code region} stretched over the rectangle, untinted.
     */
    public void draw(TextureRegion region, float x, float y, float w, float h) {
        int s = unit();
        kit.batch().setColor(Color.WHITE);
        kit.batch().draw(region, x * s, y * s, w * s, h * s);
    }
}
