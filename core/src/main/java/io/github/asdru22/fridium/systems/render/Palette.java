package io.github.asdru22.fridium.systems.render;

import com.badlogic.gdx.graphics.Color;

/**
 * Colours shared by the bars, the HUD and the damage numbers, so they match. Never change them in place.
 */
public final class Palette {
    /**
     * Dark outline around bars.
     */
    public static final Color OUTLINE = new Color(0.08f, 0.05f, 0.1f, 0.85f);
    /**
     * Light trail of what a bar just lost.
     */
    public static final Color TRAIL = new Color(1f, 0.92f, 0.7f, 1f);
    /**
     * Fill of a health bar.
     */
    public static final Color HEALTH = new Color(0.86f, 0.2f, 0.22f, 1f);
    /**
     * Soft shadow one font pixel under text.
     */
    public static final Color SHADOW = new Color(0.08f, 0.05f, 0.1f, 0.55f);

    private Palette() {
    }
}
