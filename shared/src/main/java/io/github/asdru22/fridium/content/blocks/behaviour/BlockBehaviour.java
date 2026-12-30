package io.github.asdru22.fridium.content.blocks.behaviour;

/**
 * One thing a kind of block does when something happens to it. A block is made of as many as it needs, each hearing one
 * thing or more: it implements {@link StoodOn}, {@link Struck} or {@link Charged}. One for each new thing a block does,
 * never one for a block. Shared by every block of the kind, so an implementation keeps nothing between calls.
 * <p>
 * They run on the server only. What a behaviour may do is in the {@link BlockContext} it is given.
 */
public interface BlockBehaviour {
}
