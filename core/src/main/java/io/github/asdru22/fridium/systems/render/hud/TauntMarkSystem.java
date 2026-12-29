package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.TauntMarkComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.render.Palette;
import io.github.asdru22.fridium.render.PixelKit;
import io.github.asdru22.fridium.strings.Txt;
import io.github.asdru22.fridium.text.Text;

/**
 * Counts down {@link TauntMarkComponent}s and draws each shown one as an angry ">:(" ({@code hud.taunt_mark}) over its
 * taunted mob's head, in whole screen pixels the size of a game pixel like damage numbers. It pops up with a small bounce
 * and fades at the end. Add it after {@link OverheadBarSystem}, so the mark is on top of the bar.
 */
public final class TauntMarkSystem implements GameSystem {
    /**
     * Game pixels between the bottom of the sprite and the bottom of the mark, once popped up: 0.7 of 6 above the
     * top of the body, so it sits over the head.
     */
    private static final float HEIGHT = 0.7f * (Iso.BODY_TOP + 6);
    /**
     * Game pixels the mark rises while popping up.
     */
    private static final float RISE = 4;
    /**
     * Font pixels per game pixel.
     */
    private static final int SIZE = 1;

    private final IsoView view;
    private final PixelKit kit;
    private final Viewport viewport;
    private final Vector2 screen = new Vector2();
    private final Vector3 window = new Vector3();

    public TauntMarkSystem(PixelKit kit, Viewport viewport, IsoView view) {
        this.kit = kit;
        this.viewport = viewport;
        this.view = view;
    }

    @Override
    public void update(World world, float delta) {
        world.each(TauntMarkComponent.class, mark -> mark.update(delta));

        float pixel = Iso.scale(viewport);
        int size = Math.max(1, Math.round(pixel * SIZE));
        kit.beginScreen();
        world.eachEntity(TauntMarkComponent.class, TransformComponent.class, (e, mark, t) -> {
            if (!mark.shown()) return;
            view.toScreen(t.pos, screen);
            float pop = mark.pop();
            viewport.project(window.set(screen.x + Iso.SPRITE_CENTER, screen.y + HEIGHT * size(e) - RISE + pop * RISE, 0));
            var text = Text.get(Txt.HUD_TAUNT_MARK);
            float x = Math.round(window.x - kit.font().width(text) * size / 2f);
            float y = Math.round(window.y);
            kit.text(text, x, y, size, Palette.TAUNT_MARK, Palette.OUTLINE, mark.alpha() * Math.min(1, pop));
        });
        kit.batch().end();
        kit.batch().setColor(Color.WHITE);
    }

    /**
     * Times its strip's size {@code e} is drawn at, so the mark is over the head of a large one too.
     */
    private static float size(Entity e) {
        return e.getComponent(VisualComponent.class).map(v -> v.size).orElse(1f);
    }
}
