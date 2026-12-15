package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;

/**
 * One entry of the creative mode's palette: what left click puts down and right click takes away. Each kind of thing
 * that can be put on the map is its own implementation.
 */
interface Tool {
    /**
     * Shown in the palette and the HUD.
     */
    String name();

    /**
     * Drawn in the palette.
     */
    TextureRegion icon(EditorMap map, String pool);

    /**
     * Puts this tool's thing down at {@code target}; false if nothing changed.
     */
    boolean apply(EditorMap map, Target target);

    /**
     * Takes this tool's kind of thing away at {@code target}; false if nothing changed.
     */
    boolean erase(EditorMap map, Target target);

    /**
     * What left click would put down at {@code target}, drawn faintly there; null for nothing.
     */
    Ghost ghost(EditorMap map, Target target);

    /**
     * Where the cursor is: {@code hit} is what it shows, ({@code f}, {@code g}) the tile a thing put down goes on,
     * {@code pool} the spawn pool chosen for mob markers, or null.
     */
    record Target(BlockPicker.Hit hit, int f, int g, String pool) {
    }

    /**
     * {@code region} drawn as a block on tile (f, g) with its bottom at height {@code h}, or as an actor standing
     * there when not {@code block}.
     */
    record Ghost(TextureRegion region, int f, int g, float h, boolean block) {
    }
}
