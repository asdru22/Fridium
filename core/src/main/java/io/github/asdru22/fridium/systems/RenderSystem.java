package io.github.asdru22.fridium.systems;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.components.Animator;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.components.Dying;
import io.github.asdru22.fridium.components.Facing;
import io.github.asdru22.fridium.components.HitFlash;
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
 * Entities with a {@link HitFlash} are blended toward solid white by a shader; {@link Dying} entities flash, flicker
 * and fade out.
 */
public final class RenderSystem implements GameSystem, Disposable {
	private static final Comparator<Drawable> ORDER =
			Comparator.comparingInt(Drawable::layer).thenComparingDouble(Drawable::depth);

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final List<Drawable> queue = new ArrayList<>();
	private final Vector2 screen = new Vector2();
	private final ShaderProgram shader = flashShader();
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
			float flash = e.getComponent(HitFlash.class).map(HitFlash::intensity).orElse(0f);
			var dying = e.getComponent(Dying.class);
			if (dying.isPresent() && !dying.get().visible()) return;
			flash = Math.max(flash, dying.map(Dying::flash).orElse(0f));
			float alpha = dying.map(Dying::alpha).orElse(1f);
			queue.add(new Drawable(t, clip.facing(direction), clip.bob(), direction.flip(), clipTime,
					v.layer(), Iso.depth(t.pos), flash, alpha));
		});
		queue.sort(ORDER);

		viewport.apply();
		batch.setProjectionMatrix(viewport.getCamera().combined);
		float scale = Iso.scale(viewport);
		batch.setShader(shader);
		batch.begin();
		float flash = -1;
		for (var d : queue) {
			// The flash is a uniform, so flush only when it changes; unflashed sprites still draw in one batch.
			if (d.flash != flash) {
				batch.flush();
				flash = d.flash;
				shader.setUniformf("u_flash", flash);
			}
			// Looping is decided by each animation's PlayMode: one-shot clips use NORMAL and hold their last frame.
			int frame = d.animation.getKeyFrameIndex(d.time);
			var sprite = d.animation.getKeyFrames()[frame];
			sprite.setFlip(d.flip, false);
			Iso.toScreen(d.transform.pos, screen);
			float bob = frame % 2 == 1 ? d.bob : 0;
			sprite.setPosition(Iso.snap(screen.x, scale), Iso.snap(screen.y + bob, scale));
			// Sprites are shared between entities, so set the alpha on every draw.
			sprite.setAlpha(d.alpha);
			sprite.draw(batch);
		}
		batch.end();
		batch.setShader(null);
	}

	@Override
	public void dispose() {
		shader.dispose();
	}

	/** SpriteBatch's default shader, plus {@code u_flash}: 0 draws normally, 1 draws the sprite solid white. */
	private static ShaderProgram flashShader() {
		var vertex = """
				attribute vec4 %1$s;
				attribute vec4 %2$s;
				attribute vec2 %3$s0;
				uniform mat4 u_projTrans;
				varying vec4 v_color;
				varying vec2 v_texCoords;
				void main() {
					v_color = %2$s;
					v_color.a = v_color.a * (255.0 / 254.0);
					v_texCoords = %3$s0;
					gl_Position = u_projTrans * %1$s;
				}
				""".formatted(ShaderProgram.POSITION_ATTRIBUTE, ShaderProgram.COLOR_ATTRIBUTE,
				ShaderProgram.TEXCOORD_ATTRIBUTE);
		var fragment = """
				#ifdef GL_ES
				precision mediump float;
				#endif
				varying vec4 v_color;
				varying vec2 v_texCoords;
				uniform sampler2D u_texture;
				uniform float u_flash;
				void main() {
					vec4 c = v_color * texture2D(u_texture, v_texCoords);
					gl_FragColor = vec4(mix(c.rgb, vec3(1.0), u_flash), c.a);
				}
				""";
		var shader = new ShaderProgram(vertex, fragment);
		if (!shader.isCompiled()) throw new GdxRuntimeException("Flash shader: " + shader.getLog());
		return shader;
	}

	private record Drawable(Transform transform, Animation<AtlasSprite> animation, float bob, boolean flip,
	                        float time, int layer, float depth, float flash, float alpha) {
	}
}
