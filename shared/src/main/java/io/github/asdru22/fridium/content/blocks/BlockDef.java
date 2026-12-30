package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.List;

/**
 * One kind of block a level is built from. A tile of a {@link io.github.asdru22.fridium.content.level.Level} is a stack
 * of them.
 *
 * @param id     name in saved maps and over the network
 * @param sprite drawn at the block's place; its cube sits at the bottom of the sprite, so a half block's top is
 *               lower
 * @param height in blocks: 1, or 0.5 for a half block, which only ever tops a stack
 * @param shape  what of its place nobody can be in
 * @param hidden whether only creative mode draws it, so a level's edge can be walled off without a visible wall
 * @param air    whether it is an empty place in a stack, a gap under a floating block: nobody draws or picks it, and
 *               it never tops a stack
 * @param brittle whether what charges into it brings it down ({@link io.github.asdru22.fridium.level.Pillars})
 * @param seeThrough whether it turns see-through while someone is behind it, and is looked past when aiming
 */
public record BlockDef(String id, SpriteRef sprite, float height, BlockShape shape, boolean hidden, boolean air,
                       boolean brittle, boolean seeThrough) {
    public BlockDef {
        if (height != 1 && height != 0.5f) throw new IllegalArgumentException("Block height must be 1 or 0.5: " + id);
        if (!shape.endless() && shape.top() > height)
            throw new IllegalArgumentException("Block " + id + " is taller than its place");
        if (air && !hidden) throw new IllegalArgumentException("Air must be hidden: " + id);
    }

    /**
     * What sets a block apart from a plain one, which is always drawn, and drawn whole.
     */
    public enum Trait {
        /** Only creative mode draws it. */
        HIDDEN,
        /** An empty place in a stack; implies {@link #HIDDEN}. */
        AIR,
        /** A boss that charges into it brings it down, with all that stands on it. */
        BRITTLE,
        /** It turns see-through while someone is behind it, and aiming looks past it. */
        SEE_THROUGH
    }

    /**
     * A block with {@code traits} that fills its place, a whole one or half of one.
     */
    static BlockDef of(String id, SpriteRef sprite, float height, Trait... traits) {
        return of(id, sprite, height, height < 1 ? BlockShape.HALF : BlockShape.FULL, traits);
    }

    /**
     * A block with {@code traits}. Registers itself in {@link Blocks}, so only call it for a constant there.
     */
    static BlockDef of(String id, SpriteRef sprite, float height, BlockShape shape, Trait... traits) {
        var set = List.of(traits);
        boolean air = set.contains(Trait.AIR);
        return Blocks.REGISTRY.register(new BlockDef(id, sprite, height, shape, air || set.contains(Trait.HIDDEN), air,
            set.contains(Trait.BRITTLE), set.contains(Trait.SEE_THROUGH)));
    }

    /**
     * Whether nothing may be stacked on this block, as on a half block, so every stack keeps whole-block steps under
     * its top.
     */
    public boolean capsStack() {
        return height < 1;
    }
}
