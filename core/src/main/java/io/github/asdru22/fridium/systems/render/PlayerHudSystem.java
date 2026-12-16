package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.render.Trail;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Draws the {@link PlayerComponent}'s health and mana in the top-left corner of the window: outlined bars with a light trail of
 * what was lost that drains after a short delay, like enemy bars, and "current/max" beside each. Under the mana bar, a
 * thin XP bar towards the next level with "LV N" beside it. Below them, the
 * clicks of the combo in progress, such as "R-L", or the result of the last combo, such as "ARROW RAIN CAST" or, in red, "NOT ENOUGH MANA". Sizes are in game pixels, drawn as whole screen pixels, so the HUD
 * is as sharp as the pixel art. The health bar shakes briefly when the player is hurt, the mana bar when a cast is
 * refused for lack of mana. Add it last, so it is on top of everything.
 */
public final class PlayerHudSystem implements GameSystem {
    private static final Color TEXT = Color.WHITE;
    private static final Color COMBO = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color FAILED = new Color(1f, 0.4f, 0.4f, 1f);
    /**
     * Game pixels from the window's top-left corner to the health bar's outline.
     */
    private static final int MARGIN = 4;
    /**
     * Inner width of the bars, in game pixels; the outline adds 1 on each side.
     */
    private static final int WIDTH = 48;
    /**
     * Game pixels between a bar's outline and its numbers.
     */
    private static final int TEXT_GAP = 3;
    /**
     * Game pixels between one bar's outline and the next.
     */
    private static final int BAR_GAP = 1;
    /**
     * Fraction of the bar the trail drains per second.
     */
    private static final float TRAIL_SPEED = 0.6f;
    private static final float SHAKE_TIME = 0.25f;
    /**
     * Largest shake offset, in game pixels.
     */
    private static final float SHAKE = 2;
    /**
     * Inner height of the XP bar, in game pixels.
     */
    private static final int XP_HEIGHT = 1;
    private static final Color XP_EMPTY = new Color(0.1f, 0.2f, 0.12f, 1f);
    private static final Color XP_FILL = new Color(0.45f, 0.9f, 0.4f, 1f);

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    /**
     * The player's level and XP, as the server last reported them.
     */
    private final ProgressViewComponent progress;

    private final Bar health = new Bar(4, new Color(0.25f, 0.12f, 0.15f, 1f),
        Palette.HEALTH, new Color(1f, 0.55f, 0.5f, 1f));
    private final Bar mana = new Bar(3, new Color(0.1f, 0.13f, 0.28f, 1f),
        new Color(0.25f, 0.45f, 0.95f, 1f), new Color(0.6f, 0.78f, 1f, 1f));
    private int denials = -1;

    public PlayerHudSystem(PixelKit kit, Viewport viewport, ProgressViewComponent progress) {
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.progress = progress;
    }

    @Override
    public void update(World world, float delta) {
        // The first player; after it despawns the bars stay, empty.
        var player = world.first(PlayerComponent.class).orElse(null);
        var h = player == null ? null : player.getComponent(HealthComponent.class).orElse(null);
        var m = player == null ? null : player.getComponent(ManaComponent.class).orElse(null);
        var abilities = player == null ? null : player.getComponent(AbilitiesComponent.class).orElse(null);

        boolean hurt = h != null && health.shown >= 0 && h.fraction() < health.shown;
        health.tick(delta, h == null ? 0 : h.fraction(), h == null ? 0 : h.current(), h == null ? health.max : h.max(), hurt);
        boolean denied = abilities != null && denials >= 0 && abilities.denials != denials;
        if (abilities != null) denials = abilities.denials;
        mana.tick(delta, m == null ? 0 : m.fraction(), m == null ? 0 : m.current(), m == null ? mana.max : m.max(), denied);

        int size = Math.max(1, Math.round(Iso.scale(viewport)));
        kit.beginScreen();
        int top = Gdx.graphics.getHeight() - MARGIN * size;
        top = draw(health, top, size) - BAR_GAP * size;
        if (m != null) top = draw(mana, top, size) - BAR_GAP * size;
        if (progress.known) top = drawXp(top, size) - BAR_GAP * size;
        if (abilities != null) {
            // The combo in progress, or else the result of the last one.
            boolean inCombo = !abilities.combo.isEmpty();
            String text = inCombo ? String.join("-", abilities.combo.toString().split(""))
                : abilities.messageShown > 0 ? abilities.message : null;
            var color = !inCombo && abilities.messageFailed ? FAILED : COMBO;
            if (text != null) kit.text(text, MARGIN * size, top - (PixelFont.HEIGHT + 1) * size, size, color, 1);
        }
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Draws {@code bar} with its outline's top edge at {@code top}; returns the outline's bottom edge.
     */
    private int draw(Bar bar, int top, int size) {
        int shakeX = bar.shake > 0
            ? Math.round((float) Math.sin(bar.shake * 90) * SHAKE * (bar.shake / SHAKE_TIME)) * size : 0;
        int x = MARGIN * size + shakeX;
        int y = top - (bar.height + 2) * size;
        int ix = x + size, iy = y + size;
        // Widths in whole game pixels.
        float fill = kit.bar(ix, iy, WIDTH * size, bar.height * size, size, size, Math.max(bar.shown, 0),
            bar.trail.value(), bar.empty, bar.fill, 1);
        // A highlight along the top of the fill, one game pixel tall.
        kit.rect(bar.highlight, 1, ix, iy + (bar.height - 1) * size, fill, size);

        var text = Math.round(Math.ceil(bar.current)) + "/" + Math.round(bar.max);
        int tx = x + (WIDTH + 2 + TEXT_GAP) * size;
        int ty = y + ((bar.height + 2 - PixelFont.HEIGHT) * size) / 2;
        kit.text(text, tx, ty, size, TEXT, 1);
        return y;
    }

    /**
     * Draws the XP bar with its outline's top edge at {@code top}, and the level beside it; returns the outline's
     * bottom edge. No trail: the bar empties on every level-up, which is no loss.
     */
    private int drawXp(int top, int size) {
        int x = MARGIN * size;
        int y = top - (XP_HEIGHT + 2) * size;
        kit.bar(x + size, y + size, WIDTH * size, XP_HEIGHT * size, size, size, progress.fraction(), 0,
            XP_EMPTY, XP_FILL, 1);
        int tx = x + (WIDTH + 2 + TEXT_GAP) * size;
        int ty = y + ((XP_HEIGHT + 2 - PixelFont.HEIGHT) * size) / 2;
        kit.text("LV " + progress.level, tx, ty, size, TEXT, 1);
        return y;
    }

    /**
     * One bar's look and its animation state.
     */
    private static final class Bar {
        final int height;
        final Color empty, fill, highlight;
        final Trail trail = new Trail(TRAIL_SPEED);
        /**
         * Fraction shown last frame; negative before the first.
         */
        float shown = -1;
        float shake;
        double current, max;

        Bar(int height, Color empty, Color fill, Color highlight) {
            this.height = height;
            this.empty = empty;
            this.fill = fill;
            this.highlight = highlight;
        }

        void tick(float delta, float fraction, double current, double max, boolean shakeNow) {
            this.current = current;
            this.max = max;
            shake = Math.max(0, shake - delta);
            if (shakeNow) shake = SHAKE_TIME;
            if (shown >= 0 && fraction < shown) trail.hold();
            shown = fraction;
            trail.update(delta, fraction);
        }
    }
}
