package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.IsoView;
import io.github.asdru22.fridium.components.camera.CameraShakeComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.SplittableRandom;

/**
 * Centers the camera on the entity with {@link CameraTargetComponent}, snapped to real screen pixels, offset at random by its
 * {@link CameraShakeComponent} if any. It follows the target's height with a lag, so stepping up a half block glides
 * the view instead of snapping it.
 */
public final class CameraSystem implements GameSystem {
    /**
     * How the player sees the world, turned or not.
     */
    private final IsoView view;
    /**
     * How fast the followed height closes the gap to the target's, per second: higher is snappier.
     */
    private static final float HEIGHT_FOLLOW_RATE = 12;

    private final Viewport viewport;
    /**
     * Picks each frame's shake offset.
     */
    private final SplittableRandom rng;
    private final Vector2 screen = new Vector2();
    private final Vector3 focus = new Vector3();
    /**
     * The target followed last frame, so a new one, like a respawned hero, is jumped to rather than glided to.
     */
    private Entity followed;
    /**
     * Height the camera centers on, in tiles; trails the target's.
     */
    private float height;

    public CameraSystem(Viewport viewport, IsoView view, SplittableRandom rng) {
        this.view = view;
        this.rng = rng;
        this.viewport = viewport;
    }

    /**
     * A random offset between {@code -r} and {@code r}.
     */
    private float spread(float r) {
        return (float) (rng.nextDouble() * 2 - 1) * r;
    }

    @Override
    public void update(World world, float delta) {
        float scale = Iso.scale(viewport);
        float halfW = viewport.getScreenWidth() / 2f;
        float halfH = viewport.getScreenHeight() / 2f;
        var camera = viewport.getCamera();
        world.eachEntity(CameraTargetComponent.class, TransformComponent.class, (e, c, t) -> {
            if (e != followed) {
                followed = e;
                height = t.pos.z;
            }
            height += (t.pos.z - height) * (1 - (float) Math.exp(-HEIGHT_FOLLOW_RATE * delta));
            view.toScreen(focus.set(t.pos.x, t.pos.y, height), screen);
            e.getComponent(CameraShakeComponent.class).ifPresent(s -> {
                s.tick(delta);
                float r = s.strength();
                screen.add(spread(r), spread(r));
            });
            // The camera sits at the center of the viewport. With an odd screen size that center is half a screen
            // pixel off the grid, so offset by it: then every snapped sprite lands exactly on a screen pixel.
            camera.position.set(
                (Math.round((screen.x + Iso.SPRITE_CENTER) * scale - halfW) + halfW) / scale,
                (Math.round((screen.y + Iso.SPRITE_CENTER) * scale - halfH) + halfH) / scale,
                0);
        });
        camera.update();
    }
}
