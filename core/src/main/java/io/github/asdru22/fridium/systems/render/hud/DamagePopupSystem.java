package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.render.DamagePopupComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.PixelFont;
import io.github.asdru22.fridium.render.PixelKit;

/**
 * Updates {@link DamagePopupComponent}s, spawned by {@link io.github.asdru22.fridium.looks.DamagePopups}, despawns finished ones and draws them above their target in a
 * {@link PixelFont}, in the text and colour of its {@link io.github.asdru22.fridium.components.render.PopupStyle}, with a soft shadow one font pixel below. Font pixels are whole screen
 * pixels the size of a game pixel, grown by the pop and crit scale, so numbers stay as sharp as the pixel art. Add it
 * after {@link OverheadBarSystem} so numbers are on top of sprites and bars.
 */
public final class DamagePopupSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * Game pixels between the bottom of the target's sprite and where a popup appears.
     */
    private static final float START_HEIGHT = 14;
    /**
     * Game pixels a popup lifts when it appears, and rises while fading out.
     */
    private static final float EMERGE = 8;
    private static final float RISE = 6;

    private final PixelKit kit;
    private final SpriteBatch batch;
    private final Viewport viewport;
    private final PixelFont font;
    private final Vector2 screen = new Vector2();
    private final Vector3 window = new Vector3();

    public DamagePopupSystem(PixelKit kit, Viewport viewport, IsoView view) {
        this.view = view;
        this.kit = kit;
        this.batch = kit.batch();
        this.font = kit.font();
        this.viewport = viewport;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(DamagePopupComponent.class, (e, p) -> {
            p.update(delta);
            if (p.clock.finished()) world.despawn(e);
        });

        float pixel = Iso.scale(viewport);

        kit.beginScreen();
        world.each(DamagePopupComponent.class, p -> {
            view.toScreen(p.anchor, screen);
            viewport.project(window.set(screen.x + Iso.SPRITE_CENTER, screen.y + START_HEIGHT + p.clock.emerge() * EMERGE + p.clock.fade() * RISE, 0));
            var text = p.text();
            var fill = p.fill(p.target.hasComponent(PlayerComponent.class));
            float alpha = p.clock.alpha();

            int size = Math.max(1, Math.round(pixel * p.scale()));
            float x = Math.round(window.x - font.width(text) * size / 2f);
            float y = Math.round(window.y - PixelFont.HEIGHT * size / 2f);

            kit.text(text, x, y, size, fill, alpha);
        });
        batch.end();
        batch.setColor(Color.WHITE);
    }
}
