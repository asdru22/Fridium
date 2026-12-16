package io.github.asdru22.fridium.editor;

import io.github.asdru22.fridium.text.Txt;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.blocks.BlockDef;

/**
 * Stacks one kind of block: on the tile clicked, or next to the side face clicked, level with it: filling the gap
 * there, or floating over air when that stack is lower. Right click takes the block clicked out of its stack, whatever its kind; blocks above it stay,
 * floating.
 */
final class BlockTool implements Tool {
    private final BlockDef block;
    private final TextureRegion sprite;

    BlockTool(BlockDef block, TextureRegion sprite) {
        this.block = block;
        this.sprite = sprite;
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
    public TextureRegion icon(EditorMap map, String pool) {
        return sprite;
    }

    @Override
    public boolean shows(EditorMap map, BlockPicker.Hit hit) {
        return !hit.ground() && map.stack(hit.f(), hit.g()).get(hit.index()) == block;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        return map.placeAt(target.f(), target.g(), target.slot(), block);
    }

    @Override
    public boolean erase(EditorMap map, Target target) {
        var hit = target.hit();
        return !hit.ground() && map.breakAt(hit.f(), hit.g(), hit.index());
    }

    @Override
    public Ghost ghost(EditorMap map, Target target) {
        float h = map.landing(target.f(), target.g(), target.slot(), block);
        return Float.isNaN(h) ? null : new Ghost(sprite, target.f(), target.g(), h, true);
    }
}
