package io.github.asdru22.fridium.content.blocks;

import io.github.asdru22.fridium.content.blocks.behaviour.BlockBehaviour;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * One kind of block a level is built from. A tile of a {@link io.github.asdru22.fridium.content.level.Level} is a stack
 * of them, each in one of its {@link #states}. Each is made once, so they are compared by identity.
 */
public final class BlockDef {
    /**
     * Where the sprites of blocks with variants are, each named after its block and variant.
     */
    private static final String SPRITES = "blocks/";

    private final String id;
    private final float height;
    private final BlockShape shape;
    private final boolean hidden, air, seeThrough, scattered;
    private final List<BlockBehaviour> does;
    private final Variants variants;
    private final Map<String, BlockState> states = new LinkedHashMap<>();

    /**
     * @param look gives the look of each variant
     */
    private BlockDef(String id, float height, BlockShape shape, List<Trait> traits, List<BlockBehaviour> does,
                     Variants variants, Function<String, BlockLook> look) {
        this.id = id;
        this.height = height;
        this.shape = shape;
        this.does = List.copyOf(does);
        this.variants = variants;
        air = traits.contains(Trait.AIR);
        hidden = air || traits.contains(Trait.HIDDEN);
        seeThrough = traits.contains(Trait.SEE_THROUGH);
        scattered = traits.contains(Trait.SCATTERED);
        if (height != 1 && height != 0.5f && height != 0)
            throw new IllegalArgumentException("Block height must be 1, 0.5 or 0: " + id);
        if (!shape.endless() && shape.top() > height)
            throw new IllegalArgumentException("Block " + id + " is taller than its place");
        for (var name : variants.names()) states.put(name, new BlockState(this, name, look.apply(name)));
    }

    /**
     * What sets a block apart from a plain one, which is always drawn, and drawn whole.
     */
    public enum Trait {
        /** Only creative mode draws it. */
        HIDDEN,
        /** An empty place in a stack; implies {@link #HIDDEN}. */
        AIR,
        /** It turns see-through while someone is behind it, and aiming looks past it. */
        SEE_THROUGH,
        /** It is drawn a little off the middle of its tile, so that rows of it do not line up like a grid. */
        SCATTERED
    }

    /**
     * A block with {@code traits} that fills its place, a whole one or half of one.
     */
    static BlockDef of(String id, SpriteRef sprite, float height, Trait... traits) {
        return of(id, sprite, height, height < 1 ? BlockShape.HALF : BlockShape.FULL, traits);
    }

    /**
     * A block with {@code traits}. Registers itself in {@link Blocks}, so only call it for a constant there.
     *
     * @param sprite drawn at the block's place; its cube sits at the bottom of the sprite, so a half block's top is
     *               lower
     */
    static BlockDef of(String id, SpriteRef sprite, float height, BlockShape shape, Trait... traits) {
        return of(id, BlockLook.still(sprite), height, shape, List.of(), traits);
    }

    /**
     * A plain block that fills its place and does something when something happens to it.
     */
    static BlockDef of(String id, SpriteRef sprite, List<BlockBehaviour> does) {
        return of(id, sprite, BlockShape.FULL, does);
    }

    /**
     * A block of its own {@code shape} that does something when something happens to it.
     */
    static BlockDef of(String id, SpriteRef sprite, BlockShape shape, List<BlockBehaviour> does) {
        return of(id, BlockLook.still(sprite), 1, shape, does);
    }

    /**
     * A block with {@code traits} and all it {@code does}, drawn as {@code look} says.
     */
    static BlockDef of(String id, BlockLook look, float height, BlockShape shape, List<BlockBehaviour> does,
                       Trait... traits) {
        return Blocks.REGISTRY.register(new BlockDef(id, height, shape, List.of(traits), does, Variants.NONE,
            name -> look));
    }

    /**
     * A plain block that fills its place and comes in {@code variants}, the sprite of each found by name: a block
     * {@code bridge} has {@code sprites/blocks/bridge_ns.png} for its variant {@code ns}. Registers itself like the
     * others.
     */
    static BlockDef of(String id, Variants variants) {
        return Blocks.REGISTRY.register(new BlockDef(id, 1, BlockShape.FULL, List.of(), List.of(), variants,
            name -> BlockLook.still(new SpriteRef(SPRITES + id + "_" + variants.sprite(name)))));
    }

    /**
     * Name in saved maps and over the network.
     */
    public String id() {
        return id;
    }

    /**
     * In blocks: 1, or 0.5 for a half block and 0 for a {@link #flat} one, which only ever top a stack.
     */
    public float height() {
        return height;
    }

    /**
     * Whether it takes up no height, such as a bush: it lies on the block under it, which it needs, and is no ground
     * itself.
     */
    public boolean flat() {
        return height == 0;
    }

    /**
     * What of its place nobody can be in.
     */
    public BlockShape shape() {
        return shape;
    }

    /**
     * Whether only creative mode draws it, so a level's edge can be walled off without a visible wall.
     */
    public boolean hidden() {
        return hidden;
    }

    /**
     * Whether it is an empty place in a stack, a gap under a floating block: nobody draws or picks it, and it never tops
     * a stack.
     */
    public boolean air() {
        return air;
    }

    /**
     * Whether it turns see-through while someone is behind it, and is looked past when aiming.
     */
    public boolean seeThrough() {
        return seeThrough;
    }

    /**
     * Whether it is drawn a little off the middle of its tile.
     */
    public boolean scattered() {
        return scattered;
    }

    /**
     * What of it hears {@code heard}, such as {@link io.github.asdru22.fridium.content.blocks.behaviour.StoodOn}, in the
     * order it was given them; none for most blocks.
     */
    public <T extends BlockBehaviour> List<T> behaviours(Class<T> heard) {
        return does.stream().filter(heard::isInstance).map(heard::cast).toList();
    }

    Variants variants() {
        return variants;
    }

    /**
     * Every state of it, {@link #state()} first.
     */
    public Collection<BlockState> states() {
        return Collections.unmodifiableCollection(states.values());
    }

    /**
     * The only state of a block without variants, or the first of one with.
     */
    public BlockState state() {
        return states.values().iterator().next();
    }

    /**
     * The state of variant {@code name}.
     *
     * @throws IllegalArgumentException if it has no such variant
     */
    public BlockState state(String name) {
        var state = states.get(name);
        if (state == null) throw new IllegalArgumentException("Block " + id + " has no variant '" + name + "'");
        return state;
    }

    /**
     * Whether nothing may be stacked on this block, as on a half block, so every stack keeps whole-block steps under
     * its top. A {@link #flat} block still goes on a half one.
     */
    public boolean capsStack() {
        return height < 1;
    }

    @Override
    public String toString() {
        return id;
    }
}
