package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;

/**
 * Client side: a dot that shows an entity on the minimap, given to its replica with a
 * {@link io.github.asdru22.fridium.components.render.MapMarkComponent}.
 *
 * @param color never change it in place
 * @param size  side of the dot's square, in game pixels
 * @param layer dots of a higher layer cover those of a lower one on the same spot; 0 to {@link #TOP}
 */
public record MapMark(Color color, int size, int layer) {
    public static final MapMark PET = new MapMark(new Color(0.2f, 0.55f, 0.3f, 1f), 1, 1);
    public static final MapMark MONSTER = new MapMark(new Color(0.95f, 0.55f, 0.13f, 1f), 1, 2);
    public static final MapMark TEAMMATE = new MapMark(new Color(0.2f, 0.62f, 0.32f, 1f), 2, 3);
    public static final MapMark OWN_HERO = new MapMark(new Color(0.4f, 1f, 0.4f, 1f), 3, 4);
    /**
     * The highest layer.
     */
    public static final int TOP = OWN_HERO.layer;

    /**
     * The dot of a prop, under those of all that moves, in its colour {@code rgba}
     * ({@link io.github.asdru22.fridium.content.props.PropDef#mark}).
     */
    public static MapMark prop(int rgba) {
        return new MapMark(new Color(rgba), 2, 0);
    }
}
