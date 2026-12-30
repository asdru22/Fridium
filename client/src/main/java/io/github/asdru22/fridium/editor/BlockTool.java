package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.blocks.BlockDef;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.level.MarkerKind;
import io.github.asdru22.fridium.looks.TileSprites;
import io.github.asdru22.fridium.strings.Txt;

import java.util.Map;

/**
 * Stacks one kind of block: on the tile clicked, or next to the side face clicked, level with it: filling the gap
 * there, or floating over air when that stack is lower. Right click takes the block clicked out of its stack, whatever its kind; blocks above it stay,
 * floating. A directional block, such as a bridge, goes down turned as far as the {@link Target#turn}; a path joins what is
 * around it, and is turned only where there is nothing to join. A bush and the like make way for whatever is put on them.
 */
final class BlockTool implements Tool {
    private final BlockDef block;
    private final TileSprites tiles;

    BlockTool(BlockDef block, TileSprites tiles) {
        this.block = block;
        this.tiles = tiles;
    }

    @Override
    public String name() {
        return block.id().replace('_', ' ');
    }

    @Override
    public Txt group() {
        return Txt.EDITOR_BLOCKS;
    }

    @Override
    public TextureRegion icon(EditorMap map, Map<MarkerKind.Ref, String> chosen) {
        return tiles.sprite(block.state());
    }

    @Override
    public boolean shows(EditorMap map, BlockPicker.Hit hit) {
        var stack = map.stack(hit.f(), hit.g());
        // The hit is of the last frame, and the block it points at may have been taken away since.
        return !hit.ground() && hit.index() < stack.size() && stack.get(hit.index()).block() == block;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        return map.placeAt(target.f(), target.g(), target.slot(map), placed(target));
    }

    @Override
    public boolean erase(EditorMap map, Target target) {
        var hit = target.hit();
        return !hit.ground() && map.breakAt(hit.f(), hit.g(), hit.index());
    }

    @Override
    public Ghost ghost(EditorMap map, Target target) {
        float h = map.landing(target.f(), target.g(), target.slot(map), block);
        if (Float.isNaN(h)) return null;
        var placed = map.joined(target.f(), target.g(), target.slot(map), placed(target));
        return new Ghost(tiles.sprite(placed.turned(target.view())), target.f(), target.g(), h, true);
    }

    /**
     * The block put down at {@code target}: this tool's, turned, before it joins anything.
     */
    private BlockState placed(Target target) {
        return block.state().turned(target.turn());
    }
}
