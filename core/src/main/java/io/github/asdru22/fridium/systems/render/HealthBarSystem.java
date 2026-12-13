package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Updates {@link HealthBarComponent}s and draws them above their entity's head, Clash Royale style: a level badge (when the
 * entity has a {@link LevelComponent}) over the left end of a dark outlined bar with the lost-health trail and the
 * remaining health. An entity counts as hovered while the cursor is over its sprite. Bars are drawn on top of sprites,
 * so where a bar covers the player (the {@link CameraTargetComponent}) it turns see-through instead of hiding them. Add it
 * after {@link RenderSystem}.
 */
public final class HealthBarSystem implements GameSystem {
    /**
     * Inner size of the bar, in game pixels; the outline adds 1 on each side.
     */
    private static final float WIDTH = 10;
    private static final float HEIGHT = 2;
    /**
     * Inner height of the level badge, and its minimum width: exactly the height of the digits.
     */
    private static final float BADGE_SIZE = 3.5f;
    /**
     * Size of the level digits in game pixels per font pixel: 0.7 of normal.
     */
    private static final float DIGIT_SIZE = 0.7f;
    /**
     * Opacity of the light strip along the top of the filled part.
     */
    private static final float HIGHLIGHT_ALPHA = 0.3f;
    /**
     * Game pixels between the top of the sprite's body and the bottom of the bar's outline.
     */
    private static final float OFFSET = 1;
    /**
     * Opacity of a bar that covers the player.
     */
    private static final float OVER_PLAYER_ALPHA = 0.35f;

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final Vector3 cursor = new Vector3();
    private final Vector2 screen = new Vector2();
    private final Rectangle barRect = new Rectangle();
    private final Rectangle playerRect = new Rectangle();
    private boolean hasPlayer;

    public HealthBarSystem(PixelKit kit, Viewport viewport) {
        this.kit = kit;
        this.batch = kit.batch();
        this.viewport = viewport;
    }

    @Override
    public void update(World world, float delta) {
        viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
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
        world.eachEntity(HealthBarComponent.class, TransformComponent.class, (e, bar, t) -> {
            var health = e.getComponent(HealthComponent.class);
            if (health.isEmpty()) return;
            float fraction = health.get().fraction();
            Iso.toScreen(t.pos, screen);
            boolean hovered = Iso.onBody(cursor.x - screen.x, cursor.y - screen.y);
            bar.update(delta, hovered, fraction);
            if (bar.alpha() <= 0) return;

            // While dying the bar stays up, drains to empty and fades with the body.
            var dying = e.getComponent(DyingComponent.class);
            if (dying.isPresent() && !dying.get().visible()) return;

            // Level badge at the left end, as in Clash Royale; the bar tucks under its edge.
            var level = e.getComponent(LevelComponent.class).map(l -> Integer.toString(l.level)).orElse(null);
            float badgeW = level == null ? 0 : Math.max(BADGE_SIZE, kit.font().width(level) * DIGIT_SIZE + 2 * DIGIT_SIZE);
            float total = level == null ? WIDTH + 2 : badgeW + WIDTH + 2;
            float left = Iso.snap(screen.x + Iso.SPRITE_CENTER - total / 2, scale);
            float bottom = Iso.snap(screen.y + Iso.BODY_TOP + OFFSET + 1, scale);
            float barX = left + 1 + badgeW;
            float barY = bottom + (BADGE_SIZE - HEIGHT) / 2;
            barRect.set(left, bottom - 1, total, BADGE_SIZE + 2);
            boolean overPlayer = hasPlayer && barRect.overlaps(playerRect);
            float a = bar.alpha() * dying.map(DyingComponent::alpha).orElse(1f) * (overPlayer ? OVER_PLAYER_ALPHA : 1);

            // Widths snap to screen pixels; a sliver stays while alive, so a nearly dead enemy never looks dead.
            float filled = kit.bar(barX, barY, WIDTH, HEIGHT, 1, 1 / scale, fraction, bar.trail(), Palette.BAR_BACK,
                Palette.HEALTH, a);
            kit.rect(Color.WHITE, a * HIGHLIGHT_ALPHA, barX, barY + HEIGHT - 1, filled, 1);

            if (level != null) {
                float bx = left + 1;
                kit.rect(Palette.OUTLINE, a, bx - 1, bottom - 1, badgeW + 2, BADGE_SIZE + 2);
                kit.rect(Palette.LEVEL_BADGE, a, bx, bottom, badgeW, BADGE_SIZE);
                float textX = bx + (badgeW - kit.font().width(level) * DIGIT_SIZE) / 2f;
                kit.text(level, Iso.snap(textX, scale), bottom, DIGIT_SIZE, Color.WHITE, a);
            }
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
