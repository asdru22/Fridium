package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.SpeckComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.PixelKit;

/**
 * Client side: draws every {@link SpeckComponent} as a square snapped to screen pixels, its brightness twinkling. Add
 * it after {@link RenderSystem} so specks are on top of sprites.
 */
public final class SpeckSystem implements GameSystem {
    /**
     * Twinkles per second, in radians.
     */
    private static final float TWINKLE_RATE = 14;
    /**
     * Dimmest a speck gets in its twinkle, as a share of full brightness.
     */
    private static final float DIMMEST = 0.35f;

    private final IsoView view;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final Texture pixel;
    private final Vector2 screen = new Vector2();
    private float time;

    public SpeckSystem(PixelKit kit, Viewport viewport, IsoView view) {
        this.view = view;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.pixel = kit.pixel();
    }

    @Override
    public void update(World world, float delta) {
        time += delta;
        float scale = Iso.scale(viewport);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        world.each(SpeckComponent.class, TransformComponent.class, (s, t) -> {
            view.toScreen(t.pos, screen);
            float twinkle = DIMMEST + (1 - DIMMEST) * (0.5f + 0.5f * MathUtils.sin(time * TWINKLE_RATE + s.phase()));
            batch.setColor(s.color().r, s.color().g, s.color().b, s.color().a * twinkle);
            batch.draw(pixel, Iso.snap(screen.x + Iso.SPRITE_CENTER - s.size() / 2f, scale), Iso.snap(screen.y, scale),
                s.size(), s.size());
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
