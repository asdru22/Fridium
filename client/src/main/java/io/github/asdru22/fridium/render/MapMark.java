package io.github.asdru22.fridium.render;

import com.badlogic.gdx.graphics.Color;

/**
 * Client side: the dots that show entities on the minimap, in the order they are drawn: later ones cover earlier ones
 * on the same spot. A new kind of dot is a constant here, given to the entity's replica with a
 * {@link io.github.asdru22.fridium.components.render.MapMarkComponent}.
 */
public enum MapMark {
    DOOR(new Color(0.36f, 0.78f, 1f, 1f), 2),
    CHEST(new Color(1f, 0.88f, 0.25f, 1f), 2),
    NPC(new Color(0.85f, 0.45f, 1f, 1f), 2),
    GRAVE(new Color(0.93f, 0.93f, 0.98f, 1f), 2),
    CAMPFIRE(new Color(1f, 0.6f, 0.2f, 1f), 2),
    PET(new Color(0.2f, 0.55f, 0.3f, 1f), 1),
    MONSTER(new Color(0.95f, 0.55f, 0.13f, 1f), 1),
    TEAMMATE(new Color(0.2f, 0.62f, 0.32f, 1f), 2),
    OWN_HERO(new Color(0.4f, 1f, 0.4f, 1f), 3);

    /**
     * Never change it in place.
     */
    public final Color color;
    /**
     * Side of the dot's square, in game pixels.
     */
    public final int size;

    MapMark(Color color, int size) {
        this.color = color;
        this.size = size;
    }
}
