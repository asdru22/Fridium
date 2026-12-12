package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.Animator;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.components.Facing;
import io.github.asdru22.fridium.components.Transform;
import io.github.asdru22.fridium.components.Visual;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Draws every entity with a {@link Visual}, back to front. The clip comes from the entity's {@link Animator}, the
 * front or back animation and mirroring from its {@link Facing}; entities without them play their idle clip.
 */
public final class RenderSystem implements GameSystem {
	private static final Comparator<Drawable> ORDER =
			Comparator.comparingInt(Drawable::layer).thenComparingDouble(Drawable::depth);

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final List<Drawable> queue = new ArrayList<>();
	private final Vector2 screen = new Vector2();
	/** Shared clock for entities without an {@link Animator}. */
	private float time;

	public RenderSystem(SpriteBatch batch, Viewport viewport) {
		this.batch = batch;
		this.viewport = viewport;
	}

	@Override
	public void update(World world, float delta) {
		time += delta;
		queue.clear();
		world.eachEntity(Transform.class, Visual.class, (e, t, v) -> {
			var direction = e.getComponent(Facing.class).map(f -> f.direction).orElse(Facing.Direction.DOWN_RIGHT);
			var animator = e.getComponent(Animator.class);
			var clip = v.clip(animator.map(Animator::action).orElse(Action.IDLE));
			float clipTime = animator.map(Animator::time).orElse(time);
			queue.add(new Drawable(t, clip.facing(direction), clip.bob(), direction.flip(), clipTime,
					v.layer(), Iso.depth(t.pos)));
		});
		queue.sort(ORDER);

		viewport.apply();
		batch.setProjectionMatrix(viewport.getCamera().combined);
		float scale = Iso.scale(viewport);
		batch.begin();
		for (var d : queue) {
			// Looping is decided by each animation's PlayMode: one-shot clips use NORMAL and hold their last frame.
			int frame = d.animation.getKeyFrameIndex(d.time);
			var sprite = d.animation.getKeyFrames()[frame];
			sprite.setFlip(d.flip, false);
			Iso.toScreen(d.transform.pos, screen);
			float bob = frame % 2 == 1 ? d.bob : 0;
			sprite.setPosition(Iso.snap(screen.x, scale), Iso.snap(screen.y + bob, scale));
			sprite.draw(batch);
		}
		batch.end();
	}

	private record Drawable(Transform transform, Animation<AtlasSprite> animation, float bob, boolean flip,
	                        float time, int layer, float depth) {
	}
}
