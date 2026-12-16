package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.text.Txt;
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
     * The heading this tool is listed under in the {@link ToolGrid}; tools of one kind share it.
     */
    Txt group();

    /**
     * Drawn in the palette.
     */
    TextureRegion icon(EditorMap map, String pool);

    /**
     * Whether what {@code hit} points at is this tool's thing, so Ctrl picks this tool.
     */
    boolean shows(EditorMap map, BlockPicker.Hit hit);

    /**
     * Whether {@code hit} points at the top face of its tile's top block, where decorations and markers sit.
     */
    static boolean onTop(EditorMap map, BlockPicker.Hit hit) {
        return hit.face() == BlockPicker.Face.TOP && hit.index() == map.stack(hit.f(), hit.g()).size() - 1;
    }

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
    /**
     * Where a tool acts, and what a marker put there names: {@code pool} for a mob marker, {@code to} (a map id) for
     * a door; either null while none is chosen.
     */
    record Target(BlockPicker.Hit hit, int f, int g, String pool, String to) {
        /**
         * The place in the stack at (f, g), bottom 0, that a block put down here goes in: the one above the block hit
         * on its top face, or level with it next to a side face.
         */
        int slot() {
            return hit.index() + (hit.face() == BlockPicker.Face.TOP ? 1 : 0);
        }
    }

    /**
     * {@code region} drawn as a block on tile (f, g) with its bottom at height {@code h}, or as an actor standing
     * there when not {@code block}.
     */
    record Ghost(TextureRegion region, int f, int g, float h, boolean block) {
    }
}
