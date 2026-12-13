package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.viewport.Viewport;
import io.github.asdru22.fridium.Iso;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GroundDepthComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent;
import io.github.asdru22.fridium.components.render.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.render.AreaIndicatorComponent;
import io.github.asdru22.fridium.components.render.HitFlashComponent;
import io.github.asdru22.fridium.components.render.ShadowComponent;
import io.github.asdru22.fridium.components.render.VisualComponent;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Draws every entity with a {@link VisualComponent}, back to front. The clip comes from the entity's {@link AnimatorComponent}, the
 * front or back animation and mirroring from its {@link FacingComponent}; entities without them play their idle clip.
 * Entities with a {@link HitFlashComponent} are blended toward solid white by a shader; {@link DyingComponent} entities flash, flicker
 * and fade out. Entities with {@link GroundDepthComponent} sort by the ground below them. {@link ShadowComponent}s are drawn on the
 * ground under their entity, on top of {@link AreaIndicatorComponent} circles, which it also ages. Those on the floor are drawn
 * after the floor layer and before the rest; those on raised tiles sort with the actors, just before what stands there,
 * so the blocks of a hill in front of them still hide them.
 */
public final class RenderSystem implements GameSystem, Disposable {
	private static final Comparator<Drawable> ORDER =
			Comparator.comparingInt(Drawable::layer).thenComparingDouble(Drawable::depth);
	/** Depth subtracted from a raised shadow, so it is drawn before an entity standing at the same spot. */
	private static final float SHADOW_BIAS = 0.001f;
	/** Depth subtracted from a raised indicator, so it is drawn before shadows there. */
	private static final float INDICATOR_BIAS = 0.002f;
	/** Shadow opacity on the floor. */
	private static final float SHADOW_ALPHA = 0.35f;
	/** Height above the floor, in tiles, at which a shadow reaches its smallest and faintest. */
	private static final float SHADOW_FADE_HEIGHT = 3;
	private static final float SHADOW_MIN_SCALE = 0.4f;
	private static final Color INDICATOR = new Color(0.95f, 0.15f, 0.15f, 1f);
	/** Seconds an {@link AreaIndicatorComponent} takes to fade in. */
	private static final float INDICATOR_FADE_IN = 0.12f;
	/** Pulses per second of an {@link AreaIndicatorComponent}'s opacity. */
	private static final float INDICATOR_PULSE = 2.5f;

	private final SpriteBatch batch;
	private final Viewport viewport;
	private final Level level;
	private final List<Drawable> queue = new ArrayList<>();
	private final Vector2 screen = new Vector2();
	private final Vector3 ground = new Vector3();
	private final ShaderProgram shader = flashShader();
	private final List<ShadowDraw> shadows = new ArrayList<>();
	private final List<IndicatorDraw> indicators = new ArrayList<>();
	/** Area indicator rings drawn on demand, one per width in game pixels. */
	private final Map<Integer, Texture> rings = new HashMap<>();
	/** Shadow ellipses drawn on demand, one per width in game pixels. */
	private final Map<Integer, Texture> ellipses = new HashMap<>();
	/** Shared clock for entities without an {@link AnimatorComponent}. */
	private float time;
	/** The flash uniform as last set, or -1 before the first draw of a frame. */
	private float flash;

	public RenderSystem(SpriteBatch batch, Viewport viewport, Level level) {
		this.batch = batch;
		this.viewport = viewport;
		this.level = level;
	}

	@Override
	public void update(World world, float delta) {
		time += delta;
		queue.clear();
		shadows.clear();
		indicators.clear();
		world.each(AreaIndicatorComponent.class, a -> a.age += delta);
		world.each(AreaIndicatorComponent.class, TransformComponent.class, (a, t) -> {
			float h = level.topAt(t.pos.x, t.pos.y);
			var draw = new IndicatorDraw(t.pos.x, t.pos.y, h, a, raisedDepth(t.pos.x, t.pos.y, h, INDICATOR_BIAS));
			if (h > Level.FLOOR_H) queue.add(draw);
			else indicators.add(draw);
		});
		world.eachEntity(TransformComponent.class, VisualComponent.class, (e, t, v) -> {
			var direction = e.getComponent(FacingComponent.class).map(f -> f.direction).orElse(FacingComponent.Direction.DOWN_RIGHT);
			var animator = e.getComponent(AnimatorComponent.class);
			var clip = v.clip(animator.map(AnimatorComponent::action).orElse(Action.IDLE));
			float clipTime = animator.map(AnimatorComponent::time).orElse(time);
			float flash = e.getComponent(HitFlashComponent.class).map(HitFlashComponent::intensity).orElse(0f);
			var dying = e.getComponent(DyingComponent.class);
			if (dying.isPresent() && !dying.get().visible()) return;
			flash = Math.max(flash, dying.map(DyingComponent::flash).orElse(0f));
			float alpha = dying.map(DyingComponent::alpha).orElse(1f);
			e.getComponent(ShadowComponent.class).ifPresent(s -> queueShadow(t, s, alpha));
			float depth = e.hasComponent(GroundDepthComponent.class)
					? Iso.depth(ground.set(t.pos.x, t.pos.y, level.topAt(t.pos.x, t.pos.y)))
					: Iso.depth(t.pos);
			queue.add(new SpriteDraw(t, clip.facing(direction), clip.bob(), direction.flip(), clipTime,
					v.layer(), depth, flash, alpha));
		});
		queue.sort(ORDER);

		viewport.apply();
		batch.setProjectionMatrix(viewport.getCamera().combined);
		float scale = Iso.scale(viewport);
		batch.setShader(shader);
		batch.begin();
		flash = -1;
		boolean shadowsDrawn = false;
		for (var d : queue) {
			if (!shadowsDrawn && d.layer() > VisualComponent.FLOOR) {
				drawShadows(scale);
				shadowsDrawn = true;
			}
			switch (d) {
				case SpriteDraw s -> drawSprite(s, scale);
				case ShadowDraw s -> {
					flash(0);
					drawShadow(s, scale);
				}
				case IndicatorDraw i -> {
					flash(0);
					drawIndicator(i, scale);
				}
			}
		}
		if (!shadowsDrawn) drawShadows(scale);
		batch.end();
		batch.setShader(null);
	}

	/** The flash is a uniform, so flush only when it changes; unflashed sprites still draw in one batch. */
	private void flash(float value) {
		if (value == flash) return;
		batch.flush();
		flash = value;
		shader.setUniformf("u_flash", flash);
	}

	private void drawSprite(SpriteDraw d, float scale) {
		flash(d.flash);
		// Looping is decided by each animation's PlayMode: one-shot clips use NORMAL and hold their last frame.
		int frame = d.animation.getKeyFrameIndex(d.time);
		var sprite = d.animation.getKeyFrames()[frame];
		sprite.setFlip(d.flip, false);
		Iso.toScreen(d.transformComponent.pos, screen);
		float bob = frame % 2 == 1 ? d.bob : 0;
		sprite.setPosition(Iso.snap(screen.x, scale), Iso.snap(screen.y + bob, scale));
		// Sprites are shared between entities, so set the alpha on every draw.
		sprite.setAlpha(d.alpha);
		sprite.draw(batch);
	}

	/** Depth of a flat thing on the ground at height h, a little behind whatever stands at the same spot. */
	private static float raisedDepth(float f, float g, float h, float bias) {
		return Iso.depth(new Vector3(f, g, h)) - bias;
	}

	private void queueShadow(TransformComponent t, ShadowComponent s, float alpha) {
		float h = Collision.ground(level, t.pos.x, t.pos.y);
		float rise = Math.max(0, t.pos.z - h);
		float shrink = Math.max(SHADOW_MIN_SCALE, 1 - rise / SHADOW_FADE_HEIGHT);
		int width = Math.max(1, Math.round(s.width() * shrink));
		var draw = new ShadowDraw(t.pos.x, t.pos.y, h, s.lift(), width, SHADOW_ALPHA * shrink * alpha,
				raisedDepth(t.pos.x, t.pos.y, h, SHADOW_BIAS));
		if (h > Level.FLOOR_H) queue.add(draw);
		else shadows.add(draw);
	}

	/** Draws the queued indicators and shadows flat on the floor, with the flash off. Call between begin and end. */
	private void drawShadows(float scale) {
		if (shadows.isEmpty() && indicators.isEmpty()) return;
		flash(0);
		for (var i : indicators) drawIndicator(i, scale);
		for (var s : shadows) drawShadow(s, scale);
	}

	private void drawShadow(ShadowDraw s, float scale) {
		var texture = ellipses.computeIfAbsent(s.width, RenderSystem::ellipse);
		Iso.toScreen(ground.set(s.f, s.g, s.h), screen);
		float x = screen.x + Iso.SPRITE_CENTER - texture.getWidth() / 2f;
		float y = screen.y + s.lift - texture.getHeight() / 2f;
		batch.setColor(0, 0, 0, s.alpha);
		batch.draw(texture, Iso.snap(x, scale), Iso.snap(y, scale));
		batch.setColor(Color.WHITE);
	}

	private void drawIndicator(IndicatorDraw i, float scale) {
		// A circle of radius r on the floor spans r * 2 * sqrt(2) tiles across the screen, each 8 pixels wide.
		int width = Math.max(3, Math.round(i.indicator.radius * 2 * (float) Math.sqrt(2) * 2 * Iso.UNIT));
		var texture = rings.computeIfAbsent(width, RenderSystem::ring);
		Iso.toScreen(ground.set(i.f, i.g, i.h), screen);
		float x = screen.x + Iso.SPRITE_CENTER - texture.getWidth() / 2f;
		float y = screen.y + Iso.FEET - texture.getHeight() / 2f;
		float age = i.indicator.age;
		float fade = Math.min(1, age / INDICATOR_FADE_IN);
		float pulse = 0.8f + 0.2f * MathUtils.sin(age * INDICATOR_PULSE * MathUtils.PI2);
		batch.setColor(INDICATOR.r, INDICATOR.g, INDICATOR.b, fade * pulse);
		batch.draw(texture, Iso.snap(x, scale), Iso.snap(y, scale));
		batch.setColor(Color.WHITE);
	}

	/**
	 * A white pixel-art ellipse ring {@code width} pixels wide and half as tall: a solid 1-pixel outline around a faint
	 * fill, tinted when drawn.
	 */
	private static Texture ring(int width) {
		int height = Math.max(1, Math.round(width / 2f));
		var pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
		pixmap.setBlending(Pixmap.Blending.None);
		float rx = width / 2f, ry = height / 2f;
		for (int x = 0; x < width; x++) {
			for (int y = 0; y < height; y++) {
				if (!inEllipse(x, y, rx, ry)) continue;
				// On the edge when a 4-neighbour is outside.
				boolean edge = !inEllipse(x - 1, y, rx, ry) || !inEllipse(x + 1, y, rx, ry)
						|| !inEllipse(x, y - 1, rx, ry) || !inEllipse(x, y + 1, rx, ry);
				pixmap.setColor(1, 1, 1, edge ? 1f : 0.22f);
				pixmap.drawPixel(x, y);
			}
		}
		var texture = new Texture(pixmap);
		pixmap.dispose();
		return texture;
	}

	private static boolean inEllipse(int x, int y, float rx, float ry) {
		float dx = (x + 0.5f - rx) / rx, dy = (y + 0.5f - ry) / ry;
		return dx * dx + dy * dy <= 1;
	}

	/** A white pixel-art ellipse {@code width} pixels wide and half as tall, tinted when drawn. */
	private static Texture ellipse(int width) {
		int height = Math.max(1, Math.round(width / 2f));
		var pixmap = new Pixmap(width, height, Pixmap.Format.RGBA8888);
		pixmap.setBlending(Pixmap.Blending.None);
		pixmap.setColor(Color.WHITE);
		float rx = width / 2f, ry = height / 2f;
		for (int x = 0; x < width; x++) {
			for (int y = 0; y < height; y++) {
				float dx = (x + 0.5f - rx) / rx, dy = (y + 0.5f - ry) / ry;
				if (dx * dx + dy * dy <= 1) pixmap.drawPixel(x, y);
			}
		}
		var texture = new Texture(pixmap);
		pixmap.dispose();
		return texture;
	}

	@Override
	public void dispose() {
		shader.dispose();
		ellipses.values().forEach(Texture::dispose);
		ellipses.clear();
		rings.values().forEach(Texture::dispose);
		rings.clear();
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

	/** Something to draw, sorted by layer, then by depth. */
	private sealed interface Drawable permits SpriteDraw, ShadowDraw, IndicatorDraw {
		int layer();

		float depth();
	}

	/** {@code h} is the height of the ground it lies on. Depth only matters when it is raised. */
	private record IndicatorDraw(float f, float g, float h, AreaIndicatorComponent indicator, float depth) implements Drawable {
		@Override
		public int layer() {
			return VisualComponent.ACTOR;
		}
	}

	/** {@code h} is the height of the ground it lies on. Depth only matters when it is raised. */
	private record ShadowDraw(float f, float g, float h, float lift, int width, float alpha, float depth) implements Drawable {
		@Override
		public int layer() {
			return VisualComponent.ACTOR;
		}
	}

	private record SpriteDraw(TransformComponent transformComponent, Animation<AtlasSprite> animation, float bob, boolean flip,
                              float time, int layer, float depth, float flash, float alpha) implements Drawable {
	}
}
