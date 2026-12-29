package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.ui.stage.UiStage;

/**
 * Client side: the player's level up over the game: a large title, the level reached and what it gave, a line each,
 * all of it in the middle of the screen, as {@link LevelUpPopupSystem} animates it. It takes no mouse. Sizes are in
 * font pixels.
 */
public final class LevelUpPopup extends Actor {
    /**
     * How many times the font's size the title is, once settled.
     */
    private static final int TITLE_SIZE = 2;
    /**
     * From the title's baseline to that of the line under it.
     */
    private static final int TITLE_GAP = PixelFont.LINE + 3;

    private final PixelKit kit;
    private final LevelUpPopupSystem popup;

    public LevelUpPopup(PixelKit kit, LevelUpPopupSystem popup) {
        this.kit = kit;
        this.popup = popup;
        setTouchable(Touchable.disabled);
    }

    @Override
    public void draw(Batch batch, float parentAlpha) {
        float alpha = popup.alpha() * parentAlpha;
        var gains = Text.levelGains(popup.before(), popup.level());
        int title = PixelFont.HEIGHT * TITLE_SIZE, under = TITLE_GAP + PixelFont.LINE * gains.size();
        int baseline = (int) (getHeight() + title + under) / 2 - title;
        float size = TITLE_SIZE * popup.titleScale();
        // It grows and shrinks around its middle.
        float lower = PixelFont.HEIGHT * (size - TITLE_SIZE) / 2;
        line(Text.get(Txt.HUD_LEVEL_UP), baseline - lower, size, Palette.TITLE, alpha);

        float lines = alpha * popup.linesAlpha();
        if (lines <= 0) return;
        int y = baseline - TITLE_GAP;
        line(Text.get(Txt.WINDOW_LEVEL, Integer.toString(popup.level())), y, 1, Palette.TITLE, lines);
        for (var gain : gains) {
            y -= PixelFont.LINE;
            line(gain, y, 1, Color.WHITE, lines);
        }
    }

    /**
     * {@code text} centred, its font pixels and its place rounded to whole window pixels, which keeps it sharp.
     */
    private void line(String text, float baseline, float size, Color color, float alpha) {
        int pixels = ((UiStage) getStage()).pixels();
        float sharp = Math.max(1, Math.round(size * pixels)) / (float) pixels;
        float x = (getWidth() - kit.font().width(text) * sharp) / 2;
        kit.text(text, snap(x, pixels), snap(baseline + popup.rise(), pixels), sharp, color, alpha);
    }

    private static float snap(float v, int pixels) {
        return Math.round(v * pixels) / (float) pixels;
    }
}
