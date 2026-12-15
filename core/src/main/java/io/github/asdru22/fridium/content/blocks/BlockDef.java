package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.SpriteRef;

/**
 * One kind of block a level is built from. A tile of a {@link io.github.asdru22.fridium.Level} is a stack of them.
 *
 * @param id     name in saved maps and over the network
 * @param sprite drawn at the block's place; its cube sits at the bottom of the sprite, so a half block's top is
 *               lower
 * @param height in blocks: 1, or 0.5 for a half block, which only ever tops a stack
 * @param solid  whether a tile with this block anywhere in it is a wall that actors never enter
 * @param hidden whether only creative mode draws it, so a level's edge can be walled off without a visible wall
 * @param sealed whether projectiles never enter a tile with this block anywhere in it, at any height, instead of
 *               flying over its top
 */
public record BlockDef(String id, SpriteRef sprite, float height, boolean solid, boolean hidden, boolean sealed) {
    public BlockDef {
        if (height != 1 && height != 0.5f) throw new IllegalArgumentException("Block height must be 1 or 0.5: " + id);
    }

    /**
     * A plain block: drawn everywhere, walkable, and projectiles fly over it. Add properties with the {@code as...}
     * methods.
     */
    public BlockDef(String id, SpriteRef sprite, float height) {
        this(id, sprite, height, false, false, false);
    }

    /**
     * Copy of this block that actors never enter.
     */
    public BlockDef asSolid() {
        return new BlockDef(id, sprite, height, true, hidden, sealed);
    }

    /**
     * Copy of this block that only creative mode draws.
     */
    public BlockDef asHidden() {
        return new BlockDef(id, sprite, height, solid, true, sealed);
    }

    /**
     * Copy of this block that projectiles never enter, at any height.
     */
    public BlockDef asSealed() {
        return new BlockDef(id, sprite, height, solid, hidden, true);
    }

    /**
     * Whether nothing may be stacked on this block, as on a half block, so every stack keeps whole-block steps under
     * its top.
     */
    public boolean capsStack() {
        return height < 1;
    }
}
