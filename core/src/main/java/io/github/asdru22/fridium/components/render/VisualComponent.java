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
public final class VisualComponent implements Component {
    public static final int FLOOR = 0;
    public static final int ACTOR = 1;
    /**
     * Over everything else in the world, whatever its depth, such as coins flying up to the HUD.
     */
    public static final int OVERLAY = 2;

    private final Map<Action, Clip> clips;
    private final int layer;
    private final boolean outlined;
    /**
     * How stretched the sprite is drawn, around its feet; 1 is its own size. Set by effects such as a landing squish.
     */
    public float scaleX = 1, scaleY = 1;
    /**
     * Times its own size it is drawn at, around its feet, on top of the stretch; for a mob larger than its strip.
     */
    public float size = 1;

    public VisualComponent(Map<Action, Clip> clips, int layer, boolean outlined) {
        if (!clips.containsKey(Action.IDLE)) throw new IllegalArgumentException("Visual needs an IDLE clip");
        this.clips = new EnumMap<>(clips);
        this.layer = layer;
        this.outlined = outlined;
    }

    public Map<Action, Clip> clips() {
        return clips;
    }

    public int layer() {
        return layer;
    }

    public boolean outlined() {
        return outlined;
    }

    /**
     * A visual with one animation that looks the same from every direction.
     */
    public static VisualComponent of(Animation<AtlasSprite> animation, int layer) {
        return of(animation, layer, false);
    }

    /**
     * As {@link #of(Animation, int)}, but {@code outlined}, for a character that only stands there, such as an NPC.
     */
    public static VisualComponent outlined(Animation<AtlasSprite> animation, int layer) {
        return of(animation, layer, true);
    }

    private static VisualComponent of(Animation<AtlasSprite> animation, int layer, boolean outlined) {
        return new VisualComponent(Map.of(Action.IDLE, new Clip(animation, animation, 0)), layer, outlined);
    }

    /**
     * A thing standing against a wall, such as a door: its own animation looking down-right ({@code right}) and
     * down-left ({@code left}), never mirrored, so details like a handle stay on their side; not drawn at all from
     * behind, where its wall hides it.
     */
    public static VisualComponent againstWall(Animation<AtlasSprite> right, Animation<AtlasSprite> left, int layer) {
        return new VisualComponent(Map.of(Action.IDLE, new Clip(right, null, 0, left)), layer, false);
    }

    /**
     * Whether it is drawn at all looking {@code direction} in the view: false from behind for an {@link #againstWall}
     * one.
     */
    public boolean shows(FacingComponent.Direction direction) {
        return clip(Action.IDLE).facing(direction) != null;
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
     * mirrored. {@code bob} lifts the sprite by that many game pixels on every odd frame, for a step-like hop. A null
     * {@code back} means nothing is drawn from behind. {@code frontLeft}, when not null, is drawn looking down-left
     * instead of the front one mirrored.
     */
    public record Clip(Animation<AtlasSprite> front, Animation<AtlasSprite> back, float bob,
                       Animation<AtlasSprite> frontLeft) {
        /**
         * Mirrored front and back for the left.
         */
        public Clip(Animation<AtlasSprite> front, Animation<AtlasSprite> back, float bob) {
            this(front, back, bob, null);
        }

        public Animation<AtlasSprite> facing(FacingComponent.Direction direction) {
            if (direction.back) return back;
            return direction.right || frontLeft == null ? front : frontLeft;
        }

        /**
         * Whether the animation {@link #facing} gives is drawn mirrored to look {@code direction}.
         */
        public boolean mirrors(FacingComponent.Direction direction) {
            return direction.flip() && (direction.back || frontLeft == null);
        }
    }
}
