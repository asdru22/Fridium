package io.github.asdru22.fridium.editor;

import com.badlogic.gdx.graphics.g2d.TextureRegion;
import io.github.asdru22.fridium.content.blocks.BlockDef;

/**
 * Stacks one kind of block: on the tile clicked, or next to the side face clicked. Right click takes the block
 * clicked out of its stack, whatever its kind; the blocks above drop down.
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
    public TextureRegion icon(EditorMap map, String pool) {
        return sprite;
    }

    @Override
    public boolean apply(EditorMap map, Target target) {
        return map.place(target.f(), target.g(), block);
    }

    @Override
    public boolean erase(EditorMap map, Target target) {
        var hit = target.hit();
        return !hit.ground() && map.breakAt(hit.f(), hit.g(), hit.index());
    }

    @Override
    public Ghost ghost(EditorMap map, Target target) {
        if (!map.inside(target.f(), target.g())) return null;
        var stack = map.stack(target.f(), target.g());
        if (stack.size() >= EditorMap.MAX_STACK || !stack.isEmpty() && stack.getLast().capsStack()) return null;
        return new Ghost(sprite, target.f(), target.g(), map.top(target.f(), target.g()), true);
    }
}
