package io.github.asdru22.fridium.systems.input;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;

/**
 * Points {@link AimComponent} from the entity toward the mouse cursor. The direction is measured on screen from the centre of
 * the sprite, then turned into f and g, so it matches what the player sees.
 */
public final class AimSystem implements GameSystem {
	private final Viewport viewport;
	private final Vector3 cursor = new Vector3();
	private final Vector2 screen = new Vector2();

	public AimSystem(Viewport viewport) {
		this.viewport = viewport;
	}

	@Override
	public void update(World world, float delta) {
		viewport.unproject(cursor.set(Gdx.input.getX(), Gdx.input.getY(), 0));
		world.each(MouseAimComponent.class, AimComponent.class, TransformComponent.class, (m, aim, t) -> {
			// The floor point drawn under the cursor, where an actor standing there has its feet.
			Iso.screenToWorld(cursor.x - Iso.SPRITE_CENTER, cursor.y - Iso.FEET, PhysicsSystem.FLOOR_H, aim.target);
			Iso.toScreen(t.pos, screen);
			float dx = cursor.x - (screen.x + Iso.SPRITE_CENTER);
			float dy = cursor.y - (screen.y + Iso.SPRITE_CENTER);
			if (dx * dx + dy * dy < 1) return; // cursor on the sprite's centre: keep the last aim
			Iso.screenToWorldDir(dx, dy, aim.dir).nor();
		});
	}
}
