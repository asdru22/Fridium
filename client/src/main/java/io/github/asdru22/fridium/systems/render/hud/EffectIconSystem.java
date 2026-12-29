package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.render.RadialSlot;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.looks.EffectSprites;

/**
 * Draws the {@link EffectIconsComponent} of every entity as a row of icons centred under its feet, shown and faded like
 * its health bar: while the cursor is over it or it was just hit, fading with its body as it dies, and see-through where
 * the row covers the player. Each icon sits in a
 * {@link RadialSlot} whose wipe grows as the effect runs out. The own hero has no health bar over it, so it is skipped:
 * {@link EffectHudSystem} draws its effects. Add it after {@link OverheadBarSystem}.
 */
public final class EffectIconSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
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
     * Game pixels between the bottom of the entity's shadow and the top of the slots' outline.
     */
    private static final float GAP = 1;
    /**
     * Game pixels from an entity's feet down to the bottom of its shadow.
     */
    private static final float SHADOW_DEPTH = 3;
    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final EffectSprites sprites;
    private final Vector2 screen = new Vector2();
    private final Rectangle rowRect = new Rectangle();
    private final OverheadFade fade;

    public EffectIconSystem(PixelKit kit, Viewport viewport, EffectSprites sprites, IsoView view) {
        this.view = view;
        fade = new OverheadFade(view);
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.sprites = sprites;
    }

    @Override
    public void update(World world, float delta) {
        float scale = Iso.scale(viewport);
        fade.findPlayer(world);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        world.eachEntity(EffectIconsComponent.class, TransformComponent.class, (e, icons, t) -> {
            int n = icons.size();
            var bar = e.getComponent(OverheadBarComponent.class);
            if (n == 0 || bar.isEmpty()) return;
            view.toScreen(t.pos, screen);
            // Each slot is its icon plus an outline, side by side.
            float pitch = DRAWN + 2 * OUTLINE;
            float left = Iso.snap(screen.x + Iso.SPRITE_CENTER - n * pitch / 2, scale) + OUTLINE;
            float y = Iso.snap(screen.y + Iso.FEET - SHADOW_DEPTH - GAP - DRAWN - OUTLINE, scale);
            rowRect.set(left - OUTLINE, y - OUTLINE, n * pitch, DRAWN + 2 * OUTLINE);
            float a = fade.alpha(e, bar.get().alpha(), rowRect);
            if (a <= 0) return;
            for (int i = 0; i < n; i++) {
                float x = left + i * pitch;
                RadialSlot.draw(kit, sprites.icon(icons.effect(i)), x, y, SCALE, icons.progress(i), a);
                if (icons.effect(i).counted()) RadialSlot.count(kit, Math.round(icons.power(i)), x, y, SCALE, a);
            }
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
