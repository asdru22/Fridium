package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.content.loot.CoinDrop;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * The block of a level something happens to, and what the server does for its {@link BlockBehaviour}s: the content says
 * what a block does, without knowing how a level changes or how loot falls. Good for one call only.
 */
public interface BlockContext {
    /**
     * The server tick it happens in.
     */
    int tick();

    /**
     * Takes the block away for good, with all that stands on it, and leaves what it stood on. Returns whether it did:
     * not if it is gone already, nor at the very bottom of its tile, as nothing would be left but a hole.
     */
    boolean breaks();

    /**
     * Drops coins where the block stands, rolled for each player on their own, and only theirs to pick up.
     */
    void coins(CoinDrop coins);

    /**
     * Takes {@code share} of the full health of {@code who}, from 0 to 1, whatever its defense. The hit is nobody's and
     * comes from no side; it can be dodged. Returns whether it reached them, dodged or not: not while they are
     * invulnerable.
     */
    boolean hurts(Entity who, double share);
}
