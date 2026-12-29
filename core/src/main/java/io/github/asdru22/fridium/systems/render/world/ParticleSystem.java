package io.github.asdru22.fridium.systems.render.world;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.render.ParticleComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.PixelKit;

/**
 * Moves {@link ParticleComponent}s, spawned by {@link io.github.asdru22.fridium.looks.Dust}, with gravity, bounces them on the ground and off the sides of raised tiles, despawns finished ones and draws them as squares
 * snapped to screen pixels. Add it after {@link RenderSystem} so particles are on top of sprites.
 */
public final class ParticleSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    private static final float GRAVITY = 25;
    /**
     * Share of vertical speed kept on a bounce, and of horizontal speed kept on each floor contact.
     */
    private static final float BOUNCE = 0.35f;
    private static final float FLOOR_FRICTION = 0.6f;

    private final SpriteBatch batch;
    private final Viewport viewport;
    private final Texture pixel;
    private final Vector2 screen = new Vector2();
    private final Level level;

    public ParticleSystem(PixelKit kit, Viewport viewport, Level level, IsoView view) {
        this.view = view;
        this.batch = kit.batch();
        this.viewport = viewport;
        this.level = level;
        this.pixel = kit.pixel();
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(ParticleComponent.class, (e, p) -> {
            p.age += delta;
            if (p.finished()) {
                world.despawn(e);
                return;
            }
            p.vel.z -= GRAVITY * delta;
            float wasZ = p.pos.z;
            p.pos.mulAdd(p.vel, delta);
            float top = level.blockTopAt(p.pos.x, p.pos.y, p.pos.z);
            if (Float.isNaN(top)) return;
            if (wasZ >= top) {
                p.pos.z = top;
                p.vel.z = -p.vel.z * BOUNCE;
                p.vel.x *= FLOOR_FRICTION;
                p.vel.y *= FLOOR_FRICTION;
            } else {
                // Flew into a side: back out and rebound.
                p.pos.sub(p.vel.x * delta, p.vel.y * delta, 0);
                p.vel.x *= -BOUNCE;
                p.vel.y *= -BOUNCE;
            }
        });

        float scale = Iso.scale(viewport);
        viewport.apply();
        batch.setProjectionMatrix(viewport.getCamera().combined);
        batch.begin();
        world.each(ParticleComponent.class, p -> {
            view.toScreen(p.pos, screen);
            batch.setColor(p.color.r, p.color.g, p.color.b, p.color.a * p.alpha());
            batch.draw(pixel, Iso.snap(screen.x + Iso.SPRITE_CENTER - p.size / 2f, scale), Iso.snap(screen.y, scale),
                p.size, p.size);
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
