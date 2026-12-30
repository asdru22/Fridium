package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * A block in one of its {@link Variants}: what levels are stacks of. A block without variants has a single one. Each
 * exists once, made with its {@link BlockDef}, so they are compared by identity.
 */
public final class BlockState {
    private final BlockDef block;
    private final String variant;
    private final BlockLook look;

    BlockState(BlockDef block, String variant, BlockLook look) {
        this.block = block;
        this.variant = variant;
        this.look = look;
    }

    public BlockDef block() {
        return block;
    }

    /**
     * Drawn at the block's place in the unturned view; for a turned one, draw what it is {@link #turned} to.
     */
    public BlockLook look() {
        return look;
    }

    /**
     * The first picture of its {@link #look}, for where no match runs.
     */
    public SpriteRef sprite() {
        return look.pictures().getFirst();
    }

    /**
     * Name in saved maps and over the network, which {@link Blocks#state} reads: the block's id, with the variant in
     * brackets if it has any, as {@code grass_path[ne]}.
     */
    public String id() {
        return variant.isEmpty() ? block.id() : block.id() + "[" + variant + "]";
    }

    /**
     * This block turned {@code quarters} quarter turns, the way a view turned that far counterclockwise shows it:
     * itself unless it has a direction, like a path or a bridge. When a view turns only the drawing changes, the world
     * keeps this one; the creative mode turns what it puts down with it.
     */
    public BlockState turned(int quarters) {
        var name = variant;
        for (int i = 0; i < Math.floorMod(quarters, Edge.COUNT); i++) name = block.variants().turned(name);
        return block.state(name);
    }

    /**
     * What this becomes with a block to join across each of {@code edges}, a {@link Edge#bit} each.
     */
    public BlockState fitting(int edges) {
        return block.state(block.variants().fitting(variant, edges));
    }

    /**
     * Whether a block that joins its neighbours, across {@code edge} of this one's tile, joins this one: it does if this
     * one joins its neighbours too, or leads there.
     */
    public boolean meets(Edge edge) {
        return block.variants().joins() || edge.in(block.variants().edges(variant));
    }

    @Override
    public String toString() {
        return id();
    }
}
