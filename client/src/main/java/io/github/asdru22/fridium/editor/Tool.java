package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.strings.Txt;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import java.util.Map;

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
     * Drawn in the palette; {@code chosen} is what markers put down name, by ref.
     */
    TextureRegion icon(EditorMap map, Map<MarkerKind.Ref, String> chosen);

    /**
     * Whether what {@code hit} points at is this tool's thing, so Ctrl picks this tool.
     */
    boolean shows(EditorMap map, BlockPicker.Hit hit);

    /**
     * Whether {@code hit} points at the top face of its tile's top block, where markers sit.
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
     * {@code chosen} what a marker put there names, by its kind's ref (a ref without an entry has nothing chosen),
     * {@code turn} the quarter turns given to what is put down, {@code view} the quarter turns of the view it is seen in.
     */
    record Target(BlockPicker.Hit hit, int f, int g, Map<MarkerKind.Ref, String> chosen, int turn, int view) {
        /**
         * What a marker naming a {@code ref} gets, null while nothing is chosen.
         */
        String chosen(MarkerKind.Ref ref) {
            return chosen.get(ref);
        }

        /**
         * The place in the stack at (f, g), bottom 0, that a block put down here goes in: the one above the block hit
         * on its top face, or level with it next to a side face. On a {@link BlockDef#flat flat} block it is that
         * one's own place, which {@code map} tells.
         */
        int slot(EditorMap map) {
            if (hit.face() != BlockPicker.Face.TOP) return hit.index();
            var stack = map.stack(hit.f(), hit.g());
            // The hit is of the last frame, and the block it points at may have been taken away since.
            boolean flat = !hit.ground() && hit.index() < stack.size() && stack.get(hit.index()).block().flat();
            return hit.index() + (flat ? 0 : 1);
        }
    }

    /**
     * {@code region} drawn as a block on tile (f, g) with its bottom at height {@code h}, or as an actor standing
     * there when not {@code block}. {@code facing} is the way it looks in the view, null for things that look the same
     * from everywhere.
     */
    record Ghost(TextureRegion region, int f, int g, float h, boolean block, Direction facing) {
        Ghost(TextureRegion region, int f, int g, float h, boolean block) {
            this(region, f, g, h, block, null);
        }
    }
}
