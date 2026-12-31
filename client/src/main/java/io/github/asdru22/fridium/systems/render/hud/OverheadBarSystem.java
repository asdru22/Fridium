package io.github.asdru22.fridium.systems.render.hud;

import io.github.asdru22.fridium.render.Palette;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.OverheadBarComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.ui.Pointer;

/**
 * Updates {@link OverheadBarComponent}s and draws them above their entity's head, Clash Royale style: a level badge (when the
 * entity has a {@link LevelComponent}) over the left end of a dark outlined bar with the lost-health trail and the
 * remaining health, then the shield over it ({@link AbsorbComponent}). Without a badge the bar is centered over the entity. An entity counts as hovered while the cursor
 * is over its sprite. Bars are drawn on top of sprites,
 * so where a bar covers the player (the {@link CameraTargetComponent}) it turns see-through instead of hiding them. Add it
 * after {@link io.github.asdru22.fridium.systems.render.world.RenderSystem}.
 */
public final class OverheadBarSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * Inner size of the bar, in game pixels; the outline adds 1 on each side.
     */
    private static final float WIDTH = 10;
    private static final float HEIGHT = 2;
    /**
     * Size of the level digits in game pixels per font pixel, before {@link Iso#textSize}. The badge is exactly as tall
     * as they are, and at least as wide.
     */
    private static final float DIGIT_SIZE = 0.5f;
    /**
     * Opacity of the light strip along the top of the filled part.
     */
    private static final float HIGHLIGHT_ALPHA = 0.3f;
    /**
     * Game pixels between the top of the sprite's body and the bottom of the bar's outline.
     */
    private static final float OFFSET = 1;

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final Pointer pointer;
    private final Vector2 screen = new Vector2();
    private final Rectangle barRect = new Rectangle();
    private final OverheadFade fade;

    public OverheadBarSystem(PixelKit kit, Viewport viewport, Pointer pointer, IsoView view) {
        this.view = view;
        fade = new OverheadFade(view);
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.pointer = pointer;
    }

    @Override
    public void update(World world, float delta) {
        float scale = Iso.scale(viewport);
        float digitSize = Iso.textSize(DIGIT_SIZE, scale), badgeSize = PixelFont.HEIGHT * digitSize;

        fade.findPlayer(world);

        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        world.eachEntity(OverheadBarComponent.class, TransformComponent.class, (e, bar, t) -> {
            var health = e.getComponent(HealthComponent.class);
            if (health.isEmpty()) return;
            float fraction = health.get().fraction();
            view.toScreen(t.pos, screen);
            float size = e.getComponent(VisualComponent.class).map(v -> v.size).orElse(1f);
            boolean hovered = Iso.onBody(pointer.world.x - screen.x, pointer.world.y - screen.y, size);
            bar.update(delta, hovered, fraction);
            if (bar.alpha() <= 0) return;

            // Level badge at the left end, as in Clash Royale; the bar tucks under its edge.
            var level = e.getComponent(LevelComponent.class).map(l -> Integer.toString(l.level)).orElse(null);
            float badgeW = level == null ? 0 : Math.max(badgeSize, kit.font().width(level) * digitSize + 2 * digitSize);
            float total = level == null ? WIDTH + 2 : badgeW + WIDTH + 2;
            float left = Iso.snap(screen.x + Iso.SPRITE_CENTER - total / 2, scale);
            float bottom = Iso.snap(screen.y + Iso.BODY_TOP + OFFSET + 1, scale);
            float barX = left + 1 + badgeW;
            float barY = Iso.snap(bottom + (badgeSize - HEIGHT) / 2, scale);
            barRect.set(left, bottom - 1, total, badgeSize + 2);
            // While dying the bar stays up, drains to empty and fades with the body.
            float a = fade.alpha(e, bar.alpha(), barRect);
            if (a <= 0) return;

            // Widths snap to screen pixels; a sliver stays while alive, so a nearly dead enemy never looks dead.
            float filled = kit.bar(barX, barY, WIDTH, HEIGHT, 1, 1 / scale, fraction, bar.trail(), Palette.BAR_BACK,
                bar.fill, a);
            kit.rect(Color.WHITE, a * HIGHLIGHT_ALPHA, barX, barY + HEIGHT - 1, filled, 1);
            var absorb = e.getComponent(AbsorbComponent.class);
            if (absorb.isPresent())
                kit.absorb(barX, barY, WIDTH, HEIGHT, 1 / scale, filled, absorb.get().share(health.get()), a);

            if (level != null) {
                float bx = left + 1;
                kit.rect(Palette.OUTLINE, a, bx - 1, bottom - 1, badgeW + 2, badgeSize + 2);
                kit.rect(Palette.LEVEL_BADGE, a, bx, bottom, badgeW, badgeSize);
                float textX = bx + (badgeW - kit.font().width(level) * digitSize) / 2f;
                kit.text(level, Iso.snap(textX, scale), bottom, digitSize, Color.WHITE, a);
            }
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
