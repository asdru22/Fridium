package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasRegion;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.progression.CoinCounterComponent;
import io.github.asdru22.fridium.components.progression.ProgressViewComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;

import java.util.function.BooleanSupplier;

/**
 * Client side: the coin counter in the bottom-right corner of the window, a coin icon with the player's coins beside
 * it. It fades in when coins come or go and out {@link #LINGER} seconds after the last change; it stays while
 * {@code pinned} (the character window is open) or coins are flying to it. The count ticks up as each pile lands
 * ({@link CoinCounterComponent}), and the icon hops. Sizes are in game pixels, drawn as whole screen pixels like the
 * other HUD. Sets {@link CoinCounterComponent#icon} each frame, so coins fly to where it is drawn.
 */
public final class CoinHudSystem implements GameSystem {
    /**
     * Game pixels from the window's bottom-right corner to the counter.
     */
    private static final int MARGIN = 6;
    /**
     * Size of the icon's frame, in game pixels, and the gap to the count.
     */
    private static final int ICON = 11, GAP = 1;
    /**
     * Seconds the counter stays after the last change, and seconds it takes to fade in or out.
     */
    private static final float LINGER = 3, FADE = 0.3f;
    /**
     * Seconds the icon hops for when a pile lands, and how high, in game pixels.
     */
    private static final float HOP_TIME = 0.15f;
    private static final int HOP = 1;

    private final PixelKit kit;
    private final Viewport viewport;
    private final ProgressViewComponent progress;
    private final CoinCounterComponent counter;
    private final AtlasRegion coin;
    private final BooleanSupplier pinned;

    private int lastShown = -1, lastLandings;
    /**
     * Seconds since the count last changed, how opaque the counter is, and seconds the icon still hops.
     */
    private float idle = LINGER, alpha, hop;

    public CoinHudSystem(PixelKit kit, Viewport viewport, ProgressViewComponent progress, CoinCounterComponent counter,
                         AtlasRegion coin, BooleanSupplier pinned) {
        this.kit = kit;
        this.viewport = viewport;
        this.progress = progress;
        this.counter = counter;
        this.coin = coin;
        this.pinned = pinned;
    }

    @Override
    public void update(World world, float delta) {
        int size = Iso.uiScale(viewport);
        int shown = counter.shown(progress.coins);
        idle += delta;
        hop = Math.max(0, hop - delta);
        // The first report is no change: a player who comes back with coins is not greeted by the counter.
        if (progress.known && lastShown >= 0 && shown != lastShown) idle = 0;
        if (progress.known) lastShown = shown;
        if (counter.landings != lastLandings) {
            lastLandings = counter.landings;
            hop = HOP_TIME;
        }
        boolean visible = progress.known && (idle < LINGER || counter.inFlight > 0 || pinned.getAsBoolean());
        alpha = Math.clamp(alpha + (visible ? delta : -delta) / FADE, 0, 1);

        var text = Integer.toString(shown);
        int textWidth = Math.round(kit.font().width(text));
        int x = Gdx.graphics.getWidth() / size - MARGIN - textWidth - GAP - ICON;
        int y = MARGIN;
        counter.icon.set((x + ICON / 2f) * size, (y + ICON / 2f) * size);
        if (alpha <= 0) return;

        var batch = kit.batch();
        kit.beginScreen();
        batch.setColor(1, 1, 1, alpha);
        int lift = hop > 0 ? HOP : 0;
        // The packer trims empty pixels: the offsets put what is left back in its place within the frame.
        batch.draw(coin, (x + coin.offsetX) * size, (y + lift + coin.offsetY) * size,
            coin.getRegionWidth() * size, coin.getRegionHeight() * size);
        int textLift = (ICON - PixelFont.HEIGHT) / 2;
        kit.text(text, (x + ICON + GAP) * size, (y + textLift) * size, size, Palette.GOLD, alpha);
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
