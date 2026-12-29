package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.client.BarTextStyle;
import io.github.asdru22.fridium.components.Gauge;
import io.github.asdru22.fridium.components.ability.ComboComponent;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.components.progression.XpCounterComponent;
import io.github.asdru22.fridium.components.render.Trail;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.HudLayout;
import io.github.asdru22.fridium.render.HudTooltips;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.strings.Numbers;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

import java.util.List;
import java.util.function.Supplier;

/**
 * Draws the {@link PlayerComponent}'s health and mana side by side at the bottom centre of the window: outlined bars
 * with a light trail of what was lost that drains after a short delay, like enemy bars; "current/max" of a hovered bar
 * shows as the player's {@link BarTextStyle} says, and the XP in a tooltip over its bar ({@link HudTooltips}).
 * Above them, a thin XP bar towards the next level spanning both, the level number centred over it, and beside the number
 * "+N" for a moment after XP arrives; bar, level and "+N" grow as the XP dust lands ({@link XpCounterComponent}). Over
 * those, the clicks of the combo in progress, such as "R-L", or the result of the last combo, such as "ARROW RAIN CAST"
 * or, in red, "NOT ENOUGH MANA". Placed by {@link HudLayout}; sizes are in game pixels, drawn as whole screen pixels, so
 * the HUD is as sharp as the pixel art. A shield over the player's health ({@link AbsorbComponent}) shows in its own
 * colour on the health bar. The health bar shakes briefly when the player is hurt, the mana bar when a cast
 * is refused for lack of mana.
 */
public final class PlayerHudSystem implements GameSystem {
    private static final Color TEXT = Color.WHITE;
    private static final Color COMBO = new Color(1f, 0.85f, 0.4f, 1f);
    private static final Color FAILED = new Color(1f, 0.4f, 0.4f, 1f);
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
     * Seconds "+N" stays after the last XP landed, the last of them spent fading out.
     */
    private static final float GAIN_TIME = 2, GAIN_FADE = 0.5f;
    /**
     * Game pixels between the level number and "+N".
     */
    private static final int GAIN_GAP = 3;

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    /**
     * The player's level and XP, as the server last reported them.
     */
    private final ProgressViewComponent progress;
    private final XpCounterComponent counter;
    private final HudTooltips tooltips;
    private final Supplier<BarTextStyle> barText;

    private final Bar health = new Bar(new Color(0.25f, 0.12f, 0.15f, 1f),
        Palette.HEALTH, new Color(1f, 0.55f, 0.5f, 1f));
    private final Bar mana = new Bar(new Color(0.1f, 0.13f, 0.28f, 1f),
        new Color(0.25f, 0.45f, 0.95f, 1f), new Color(0.6f, 0.78f, 1f, 1f));
    private int denials = -1;
    /**
     * The XP "+N" shows, the counter's total when last looked at, and seconds since XP last landed.
     */
    private int gain, landedSeen;
    private float sinceGain = GAIN_TIME;

    public PlayerHudSystem(PixelKit kit, Viewport viewport, ProgressViewComponent progress,
                           XpCounterComponent counter, HudTooltips tooltips,
                           Supplier<BarTextStyle> barText) {
        this.tooltips = tooltips;
        this.barText = barText;
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.progress = progress;
        this.counter = counter;
    }

    @Override
    public void update(World world, float delta) {
        // The first player; after it despawns the bars stay, empty.
        var player = world.first(PlayerComponent.class);
        var combo = player.flatMap(p -> p.getComponent(ComboComponent.class)).orElse(null);

        player.flatMap(p -> p.getComponent(HealthComponent.class)).ifPresentOrElse(
            h -> {
                health.follow(delta, h, health.lost(h.current(), h.max()));
                health.absorb = player.flatMap(p -> p.getComponent(AbsorbComponent.class)).map(a -> a.share(h)).orElse(0f);
            },
            () -> {
                health.drain(delta);
                health.absorb = 0;
            });
        boolean denied = combo != null && denials >= 0 && combo.denials != denials;
        if (combo != null) denials = combo.denials;
        player.flatMap(p -> p.getComponent(ManaComponent.class)).ifPresentOrElse(
            m -> mana.follow(delta, m, denied),
            () -> mana.drain(delta));

        sinceGain += delta;
        if (counter.landed != landedSeen) {
            gain = (sinceGain < GAIN_TIME ? gain : 0) + counter.landed - landedSeen;
            landedSeen = counter.landed;
            sinceGain = 0;
        }

        int size = Iso.uiScale(viewport);
        var layout = new HudLayout(Gdx.graphics.getWidth() / size);
        kit.beginScreen();
        draw(health, layout.health(), size);
        draw(mana, layout.mana(), size);
        if (progress.known) drawXp(layout, size);
        if (combo != null) {
            // The combo in progress, or else the result of the last one.
            boolean inCombo = !combo.combo.isEmpty();
            String text = inCombo ? String.join("-", combo.combo.toString().split(""))
                : combo.messageShown > 0 ? combo.message : null;
            var color = !inCombo && combo.messageFailed ? FAILED : COMBO;
            if (text != null) center(text, layout.width(), layout.comboBaseline(), size, color);
        }
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Draws {@code bar} with its outline filling {@code r}.
     */
    private void draw(Bar bar, HudLayout.Rect r, int size) {
        int shakeX = bar.shake > 0
            ? Math.round((float) Math.sin(bar.shake * 90) * SHAKE * (bar.shake / SHAKE_TIME)) : 0;
        int x = (r.x() + 1 + shakeX) * size, y = (r.y() + 1) * size;
        int width = r.w() - 2, height = r.h() - 2;
        // Widths in whole game pixels.
        float fill = kit.bar(x, y, width * size, height * size, size, size, Math.max(bar.shown, 0),
            bar.trail.value(), bar.empty, bar.fill, 1);
        // A highlight along the top of the fill, one game pixel tall.
        kit.rect(bar.highlight, 1, x, y + (height - 1) * size, fill, size);
        kit.absorb(x, y, width * size, height * size, size, fill, bar.absorb, 1);

        var text = Numbers.compact(Math.ceil(bar.current)) + "/" + Numbers.compact(Math.round(bar.max));
        barText.get().look().show(text, r, tooltips, inside -> {
            int left = r.x() + (r.w() - Math.round(kit.font().width(inside))) / 2 + shakeX;
            // Centred between the outline's rows.
            kit.text(inside, left * size, (r.y() + (r.h() - PixelFont.HEIGHT) / 2) * size, size, TEXT, 1);
        });
    }

    /**
     * The XP bar, the level and "+N". No trail: the bar empties on every level-up, which is no loss.
     */
    private void drawXp(HudLayout layout, int size) {
        var shown = counter.shown(progress);
        var r = layout.xp();
        kit.bar((r.x() + 1) * size, (r.y() + 1) * size, (r.w() - 2) * size, (r.h() - 2) * size, size, size,
            shown.fraction(), 0, Palette.XP_EMPTY, Palette.XP_FILL, 1);
        tooltips.offer(r, List.of(progress.xpToNext <= 0 ? Text.get(Txt.WINDOW_MAX_LEVEL)
            : Text.get(Txt.WINDOW_XP, Numbers.compact(progress.xp), Numbers.compact(progress.xpToNext))));

        var level = Integer.toString(shown.level());
        center(level, layout.width(), layout.levelBaseline(), size, Palette.XP_FILL);
        float alpha = Math.clamp((GAIN_TIME - sinceGain) / GAIN_FADE, 0, 1);
        if (alpha <= 0) return;
        int x = (layout.width() + Math.round(kit.font().width(level))) / 2 + GAIN_GAP;
        kit.text(Text.get(Txt.HUD_XP_GAINED, Numbers.compact(gain)), x * size, layout.levelBaseline() * size, size,
            TEXT, alpha);
    }

    private void center(String text, int width, int baseline, int size, Color color) {
        int x = (width - Math.round(kit.font().width(text))) / 2;
        kit.text(text, x * size, baseline * size, size, color, 1);
    }

    /**
     * One bar's look and its animation state.
     */
    private static final class Bar {
        final Color empty, fill, highlight;
        final Trail trail = new Trail(TRAIL_SPEED);
        /**
         * Fraction shown last frame; negative before the first.
         */
        float shown = -1;
        float shake;
        /**
         * Share of the bar a shield takes up ({@link AbsorbComponent}); 0 for none.
         */
        float absorb;
        double current, max;

        Bar(Color empty, Color fill, Color highlight) {
            this.empty = empty;
            this.fill = fill;
            this.highlight = highlight;
        }

        /**
         * Whether {@code current} of {@code max} is a loss since the last frame. A maximum that changed, as by putting
         * on armour, moves the fraction without one.
         */
        boolean lost(double current, double max) {
            return shown >= 0 && max == this.max && current < this.current;
        }

        /**
         * Shows {@code gauge}, shaking the bar if {@code shakeNow}.
         */
        void follow(float delta, Gauge gauge, boolean shakeNow) {
            tick(delta, gauge.fraction(), gauge.current(), gauge.max(), shakeNow);
        }

        /**
         * Shows the bar empty, as with no player, keeping the last maximum.
         */
        void drain(float delta) {
            tick(delta, 0, 0, max, false);
        }

        private void tick(float delta, float fraction, double current, double max, boolean shakeNow) {
            if (lost(current, max)) trail.hold();
            else if (max != this.max) trail.reset();
            this.current = current;
            this.max = max;
            shake = Math.max(0, shake - delta);
            if (shakeNow) shake = SHAKE_TIME;
            shown = fraction;
            trail.update(delta, fraction);
        }
    }
}
