package io.github.asdru22.fridium.screens.splash;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.utils.ScreenUtils;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.systems.render.PixelFont;
import io.github.asdru22.fridium.systems.render.PixelKit;
import io.github.asdru22.fridium.text.Text;
import io.github.asdru22.fridium.text.Txt;

import java.util.List;

/**
 * Who made the game, shown once before the first menu: an asanoha star that fills up triangle by triangle and jumps off
 * the name below it, then the same pattern fading in in two corners of the window. {@link SplashTimeline} says when. Goes on to {@code done} at its
 * end, or at any key or click.
 */
public final class SplashScreen extends ScreenAdapter {
    private static final Color STAR = new Color(0.85f, 0.75f, 0.63f, 1f);
    /**
     * The pattern at the top of the window and at its bottom, blended in between.
     */
    private static final Color PATTERN_TOP = new Color(0.3f, 0.8f, 0.72f, 1f);
    private static final Color PATTERN_BOTTOM = new Color(0.5f, 0.3f, 0.8f, 1f);
    /**
     * Font pixels from the middle of the star to its tips, and how thick its lines are.
     */
    private static final int RADIUS = 40;
    private static final float THICKNESS = 3.2f;
    /**
     * The name's font pixels per font pixel of the rest, as for the menus' titles.
     */
    private static final int NAME_SIZE = 2;
    private static final int NAME_HEIGHT = PixelFont.HEIGHT * NAME_SIZE;
    /**
     * How far letters reach below the baseline.
     */
    private static final int DESCENT = 2 * NAME_SIZE;
    /**
     * Font pixels between the name and the star at rest.
     */
    private static final int GAP = 12;
    /**
     * Rows of the pattern in the window's height, and triangle sides in its width, at the size that suits each. The
     * smaller size is used, so the pattern leaves the middle of any window free.
     */
    private static final float ROWS = 9.5f, SIDES = 13.5f;
    /**
     * Longest step of the animation in seconds, so the pause while the game loads does not skip its start.
     */
    private static final float MAX_STEP = 0.05f;

    private final PixelKit kit;
    private final Runnable done;
    private final PixelLines lines;
    private final List<List<Stroke>> star = Asanoha.star(RADIUS);
    private final SplashTimeline timeline = new SplashTimeline(DESCENT + NAME_HEIGHT + GAP);
    private final Color color = new Color();
    private CornerPattern topRight, bottomLeft;
    private int width, height, size;
    private float time;

    public SplashScreen(PixelKit kit, Runnable done) {
        this.kit = kit;
        this.done = done;
        lines = new PixelLines(kit);
    }

    @Override
    public void resize(int width, int height) {
        // Minimized.
        if (width == 0 || height == 0) return;
        this.width = width;
        this.height = height;
        // As the menus scale their text.
        size = Math.max(3, Math.min(width, height) / 210);
        float triangle = (float) Math.sqrt(3) / 2;
        float side = Math.min(width / SIDES, height / ROWS / triangle) / size;
        int half = Math.max(2, Math.round(side / 2)), row = Math.round(half * 2 * triangle);
        topRight = new CornerPattern(CornerPattern.TOP_RIGHT, half, row);
        bottomLeft = new CornerPattern(CornerPattern.BOTTOM_LEFT, half, row);
    }

    @Override
    public void render(float delta) {
        time += Math.min(delta, MAX_STEP);
        ScreenUtils.clear(Palette.BACKDROP);
        kit.beginScreen();
        pattern(topRight, width - size, height - size, -1);
        pattern(bottomLeft, 0, 0, 1);
        nameAndStar();
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
        // Last, as going on disposes this screen.
        if (time >= timeline.end() || Gdx.input.isKeyJustPressed(Keys.ANY_KEY) || Gdx.input.justTouched()) done.run();
    }

    /**
     * Draws {@code pattern} from the corner pixel at (x, y), {@code dir} both right and up.
     */
    private void pattern(CornerPattern pattern, int x, int y, int dir) {
        lines.place(x, y, size, dir, dir);
        pattern.draw(timeline.pattern(time), (stroke, visible) -> {
            float up = (y + dir * (stroke.y1() + stroke.y2()) / 2 * size) / height;
            color.set(PATTERN_BOTTOM).lerp(PATTERN_TOP, Math.clamp(up, 0, 1));
            lines.thin(stroke, blend(color, visible * timeline.visible(time)));
        });
    }

    private void nameAndStar() {
        // The name and the star at rest over it, together in the middle of the window.
        int baseline = height / 2 - (NAME_HEIGHT + GAP + 2 * RADIUS) / 2 * size;
        int start = baseline + (RADIUS - DESCENT) * size;
        int middle = start + Math.round(timeline.height(time) * size);
        if (time > SplashTimeline.JUMP_START) {
            kit.centered(Text.get(Txt.SPLASH_STUDIO), blend(color.set(Color.WHITE), timeline.visible(time)), width, baseline, size * NAME_SIZE);
            // The star uncovers the name as it rises: what is higher than its lowest tip is still hidden.
            int tip = middle - RADIUS * size, top = baseline + (NAME_HEIGHT + DESCENT) * size;
            kit.rect(Palette.BACKDROP, 1, 0, tip, width, top - tip);
        }
        blend(color.set(STAR), timeline.visible(time));
        for (int i = 0; i < timeline.cells(time); i++) {
            float out = timeline.pop(i, time) * size;
            double outward = Asanoha.outward(i);
            lines.place((width - size) / 2 + Math.round(Math.cos(outward) * out),
                middle + Math.round(Math.sin(outward) * out), size, 1, 1);
            for (var stroke : star.get(i)) lines.thick(stroke, THICKNESS, color);
        }
    }

    /**
     * Blends {@code color} into the background, all of it left at a {@code visible} of 1, none at 0. Lines overlap, so
     * making them transparent would show where.
     */
    private static Color blend(Color color, float visible) {
        return color.lerp(Palette.BACKDROP, 1 - visible);
    }
}
