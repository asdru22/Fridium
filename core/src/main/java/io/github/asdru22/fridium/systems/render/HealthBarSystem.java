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
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.HealthBarComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Updates {@link HealthBarComponent}s and draws them under their entity's feet: a dark outline, the lost-health trail and the
 * remaining health. An entity counts as hovered while the cursor is over its sprite. Bars are drawn on top of sprites,
 * so where a bar covers the player (the {@link CameraTargetComponent}) it turns see-through instead of hiding them. Add it
 * after {@link RenderSystem}.
 */
public final class HealthBarSystem implements GameSystem {
    /**
     * Inner size of the bar, in game pixels; the outline adds 1 on each side.
     */
    private static final float WIDTH = 12;
    private static final float HEIGHT = 2;
    /**
     * Game pixels between the bottom of the sprite and the top of the bar's outline. Raise to tuck it under the feet.
     */
    private static final float OFFSET = 0;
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

            float x = Iso.snap(screen.x + Iso.SPRITE_CENTER - WIDTH / 2, scale);
            float y = Iso.snap(screen.y - OFFSET - HEIGHT - 1, scale);
            barRect.set(x - 1, y - 1, WIDTH + 2, HEIGHT + 2);
            boolean overPlayer = hasPlayer && barRect.overlaps(playerRect);
            float a = bar.alpha() * dying.map(DyingComponent::alpha).orElse(1f) * (overPlayer ? OVER_PLAYER_ALPHA : 1);

            // Widths snap to screen pixels; a sliver stays while alive, so a nearly dead enemy never looks dead.
            kit.bar(x, y, WIDTH, HEIGHT, 1, 1 / scale, fraction, bar.trail(), null, Palette.HEALTH, a);
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
