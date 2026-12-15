package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EffectSprites;

/**
 * Draws the {@link EffectIconsComponent} of every entity as a row of icons centred under its feet, shown and faded like
 * its health bar: while the cursor is over it or it was just hit, fading with its body as it dies, and see-through where
 * the row covers the player. Each icon sits in a
 * dark outlined slot, with a clockwise radial wipe over it: a translucent white wedge, starting at twelve o'clock, that
 * grows as the effect runs out and covers the whole icon when it ends. Add it after {@link HealthBarSystem}.
 */
public final class EffectIconSystem implements GameSystem {
    private static final int SIZE = EffectSprites.SIZE;
    /**
     * Drawn size of an icon pixel, in game pixels: 1/3 draws the icons at a third of their size.
     */
    private static final float SCALE = 1/3f;
    /**
     * Drawn size of a slot's icon, and of its outline.
     */
    private static final float DRAWN = SIZE * SCALE;
    private static final float OUTLINE = SCALE;
    /**
     * Opacity of the wipe.
     */
    private static final float WIPE_ALPHA = 0.3f;
    /**
     * Game pixels between the bottom of the entity's shadow and the top of the slots' outline.
     */
    private static final float GAP = 1;
    /**
     * Game pixels from an entity's feet down to the bottom of its shadow.
     */
    private static final float SHADOW_DEPTH = 3;
    /**
     * Per pixel of an icon, row by row from the bottom: how far round the clock it is, from 0 at twelve o'clock to 1,
     * so a pixel is wiped once the effect's progress passes it.
     */
    private static final float[] CLOCK = new float[SIZE * SIZE];

    static {
        float mid = SIZE / 2f;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                double angle = Math.atan2(x + 0.5f - mid, y + 0.5f - mid);
                if (angle < 0) angle += 2 * Math.PI;
                CLOCK[y * SIZE + x] = (float) (angle / (2 * Math.PI));
            }
        }
    }

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final EffectSprites sprites;
    private final Vector2 screen = new Vector2();
    private final Rectangle rowRect = new Rectangle();
    private final Rectangle playerRect = new Rectangle();
    private boolean hasPlayer;

    public EffectIconSystem(PixelKit kit, Viewport viewport, EffectSprites sprites) {
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        float scale = Iso.scale(viewport);
        hasPlayer = false;
        world.each(CameraTargetComponent.class, TransformComponent.class, (c, t) -> {
            Iso.toScreen(t.pos, screen);
            playerRect.set(screen.x + Iso.BODY_LEFT, screen.y + Iso.BODY_BOTTOM,
                Iso.BODY_RIGHT - Iso.BODY_LEFT, Iso.BODY_TOP - Iso.BODY_BOTTOM);
            hasPlayer = true;
        });
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        world.eachEntity(EffectIconsComponent.class, TransformComponent.class, (e, icons, t) -> {
            int n = icons.size();
            var bar = e.getComponent(HealthBarComponent.class);
            if (n == 0 || bar.isEmpty() || bar.get().alpha() <= 0) return;
            var dying = e.getComponent(DyingComponent.class);
            if (dying.isPresent() && !dying.get().visible()) return;
            Iso.toScreen(t.pos, screen);
            // Each slot is its icon plus an outline, side by side.
            float pitch = DRAWN + 2 * OUTLINE;
            float left = Iso.snap(screen.x + Iso.SPRITE_CENTER - n * pitch / 2, scale) + OUTLINE;
            float y = Iso.snap(screen.y + Iso.FEET - SHADOW_DEPTH - GAP - DRAWN - OUTLINE, scale);
            rowRect.set(left - OUTLINE, y - OUTLINE, n * pitch, DRAWN + 2 * OUTLINE);
            boolean overPlayer = hasPlayer && rowRect.overlaps(playerRect);
            float a = bar.get().alpha() * dying.map(DyingComponent::alpha).orElse(1f)
                * (overPlayer ? HealthBarSystem.OVER_PLAYER_ALPHA : 1);
            for (int i = 0; i < n; i++) {
                float x = left + i * pitch;
                kit.rect(Palette.OUTLINE, a, x - OUTLINE, y - OUTLINE, DRAWN + 2 * OUTLINE, DRAWN + 2 * OUTLINE);
                kit.rect(Palette.BAR_BACK, a, x, y, DRAWN, DRAWN);
                batch.setColor(1, 1, 1, a);
                batch.draw(sprites.icon(icons.effect(i)), x, y, DRAWN, DRAWN);
                wipe(icons.progress(i), x, y, a);
            }
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }

    /**
     * Covers the pixels of the slot at (x, y) that {@code progress} has swept past, as one rectangle per run in a row.
     */
    private void wipe(float progress, float x, float y, float alpha) {
        if (progress <= 0) return;
        for (int row = 0; row < SIZE; row++) {
            int run = -1;
            for (int col = 0; col <= SIZE; col++) {
                boolean wiped = col < SIZE && CLOCK[row * SIZE + col] < progress;
                if (wiped && run < 0) run = col;
                if (!wiped && run >= 0) {
                    kit.rect(Color.WHITE, alpha * WIPE_ALPHA, x + run * SCALE, y + row * SCALE, (col - run) * SCALE, SCALE);
                    run = -1;
                }
            }
        }
    }
}
