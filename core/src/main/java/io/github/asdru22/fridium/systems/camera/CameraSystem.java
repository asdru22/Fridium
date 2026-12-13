package io.github.asdru22.fridium.systems.camera;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.camera.CameraShakeComponent;
import io.github.asdru22.fridium.components.camera.CameraTargetComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

/**
 * Centers the camera on the entity with {@link CameraTargetComponent}, snapped to real screen pixels, offset at random by its
 * {@link CameraShakeComponent} if any.
 */
public final class CameraSystem implements GameSystem {
	private final Viewport viewport;
	private final Vector2 screen = new Vector2();

	public CameraSystem(Viewport viewport) {
		this.viewport = viewport;
	}

	@Override
	public void update(World world, float delta) {
		float scale = Iso.scale(viewport);
		float halfW = viewport.getScreenWidth() / 2f;
		float halfH = viewport.getScreenHeight() / 2f;
		var camera = viewport.getCamera();
		world.eachEntity(CameraTargetComponent.class, TransformComponent.class, (e, c, t) -> {
			Iso.toScreen(t.pos, screen);
			e.getComponent(CameraShakeComponent.class).ifPresent(s -> {
				s.tick(delta);
				float r = s.strength();
				screen.add(MathUtils.random(-r, r), MathUtils.random(-r, r));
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
