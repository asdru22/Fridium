package io.github.asdru22.fridium.components.render;

import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.TextureAtlas.AtlasSprite;
import io.github.asdru22.fridium.components.animation.AnimatorComponent.Action;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.ecs.Component;

import java.util.EnumMap;
import java.util.Map;

/**
 * What to draw for an entity: one {@link Clip} per {@link Action}. Actions without a clip fall back to
 * {@link Action#IDLE}. Lower layers are drawn first; inside a layer, entities are sorted by depth. {@code outlined}
 * sprites get a black outline drawn by the renderer's shader, so their frames are drawn without one: they must come
 * from a {@link io.github.asdru22.fridium.entities.SpriteAtlas}, whose padding the outline stays inside.
 */
public record VisualComponent(Map<Action, Clip> clips, int layer, boolean outlined) implements Component {
    public static final int FLOOR = 0;
    public static final int ACTOR = 1;
    /**
     * Over everything else in the world, whatever its depth, such as coins flying up to the HUD.
     */
    public static final int OVERLAY = 2;

    public VisualComponent {
        if (!clips.containsKey(Action.IDLE)) throw new IllegalArgumentException("Visual needs an IDLE clip");
        clips = new EnumMap<>(clips);
    }

    /**
     * A visual with one animation that looks the same from every direction.
     */
    public static VisualComponent of(Animation<AtlasSprite> animation, int layer) {
        return new VisualComponent(Map.of(Action.IDLE, new Clip(animation, animation, 0)), layer, false);
    }

    /**
     * Whether it has its own clip for {@code action}, not only the {@link Action#IDLE} fallback.
     */
    public boolean has(Action action) {
        return clips.containsKey(action);
    }

    public Clip clip(Action action) {
        return clips.getOrDefault(action, clips.get(Action.IDLE));
    }

    /**
     * A front-facing and a rear-facing animation. Entities without a {@link FacingComponent} always use the front one, not
     * mirrored. {@code bob} lifts the sprite by that many game pixels on every odd frame, for a step-like hop.
     */
    public record Clip(Animation<AtlasSprite> front, Animation<AtlasSprite> back, float bob) {
        public Animation<AtlasSprite> facing(FacingComponent.Direction direction) {
            return direction.back ? back : front;
        }
    }
}
