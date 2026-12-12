package io.github.asdru22.fridium.components;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.components.Animator.Action;
import io.github.asdru22.fridium.ecs.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * What to draw for an entity: one {@link Clip} per {@link Action}. Actions without a clip fall back to
 * {@link Action#IDLE}. Lower layers are drawn first; inside a layer, entities are sorted by depth.
 */
public record Visual(Map<Action, Clip> clips, int layer) implements Component {
	public static final int FLOOR = 0;
	public static final int ACTOR = 1;

	public Visual {
		if (!clips.containsKey(Action.IDLE)) throw new IllegalArgumentException("Visual needs an IDLE clip");
		clips = new EnumMap<>(clips);
	}

	/** A visual with one animation that looks the same from every direction. */
	public static Visual of(Animation<AtlasSprite> animation, int layer) {
		return new Visual(Map.of(Action.IDLE, new Clip(animation, animation, 0)), layer);
	}

	public Clip clip(Action action) {
		return clips.getOrDefault(action, clips.get(Action.IDLE));
	}

	/**
	 * A front-facing and a rear-facing animation. Entities without a {@link Facing} always use the front one, not
	 * mirrored. {@code bob} lifts the sprite by that many game pixels on every odd frame, for a step-like hop.
	 */
	public record Clip(Animation<AtlasSprite> front, Animation<AtlasSprite> back, float bob) {
		public Animation<AtlasSprite> facing(Facing.Direction direction) {
			return direction.back ? back : front;
		}
	}
}
