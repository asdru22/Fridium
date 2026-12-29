package io.github.asdru22.fridium.systems.render.hud;

import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * How opaque to draw what is drawn over an entity along with its
 * {@link io.github.asdru22.fridium.components.render.OverheadBarComponent}, the bar itself included: as visible as the
 * bar, fading with the body while it dies, gone once the body is, and see-through where it covers the player (the
 * {@link CameraTargetComponent}), since it is drawn on top of sprites and would hide them. One per system; call {@link #findPlayer} once a frame before {@link #alpha}.
 */
final class OverheadFade {
    /**
     * Opacity of what covers the player.
     */
    private static final float OVER_PLAYER_ALPHA = 0.35f;

    private final IsoView view;
    private final Rectangle playerRect = new Rectangle();
    private final Vector2 screen = new Vector2();
    private boolean hasPlayer;

    OverheadFade(IsoView view) {
        this.view = view;
    }

    /**
     * Finds where the player's body is drawn this frame.
     */
    void findPlayer(World world) {
        hasPlayer = false;
        world.each(CameraTargetComponent.class, TransformComponent.class, (c, t) -> {
            view.toScreen(t.pos, screen);
            playerRect.set(screen.x + Iso.BODY_LEFT, screen.y + Iso.BODY_BOTTOM,
                Iso.BODY_RIGHT - Iso.BODY_LEFT, Iso.BODY_TOP - Iso.BODY_BOTTOM);
            hasPlayer = true;
        });
    }

    /**
     * Opacity of something drawn over {@code e} in {@code drawn} (game pixels), given its health bar's {@code barAlpha};
     * 0 or less when it is not drawn at all.
     */
    float alpha(Entity e, float barAlpha, Rectangle drawn) {
        if (barAlpha <= 0) return 0;
        var dying = e.getComponent(DyingComponent.class);
        if (dying.isPresent() && !dying.get().visible()) return 0;
        boolean overPlayer = hasPlayer && drawn.overlaps(playerRect);
        return barAlpha * dying.map(DyingComponent::alpha).orElse(1f) * (overPlayer ? OVER_PLAYER_ALPHA : 1);
    }
}
