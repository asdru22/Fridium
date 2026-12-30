package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: tells the blocks of the level in play of what hits them, for the {@link HitResolver}. An interface, as
 * what a block does then is up to the match. Safe while iterating.
 */
public interface BlockHits {
    /**
     * Of a level whose blocks nothing happens to.
     */
    BlockHits NONE = new BlockHits() {
        @Override
        public void struck(World world, HitResolver hits, Entity hero, StruckArea area) {
        }

        @Override
        public boolean charged(World world, HitResolver hits, Entity mob, GridPoint2 tile) {
            return false;
        }
    };

    /**
     * An attack of {@code hero} hits every block in {@code area}.
     *
     * @param hits for what a block does to somebody
     */
    void struck(World world, HitResolver hits, Entity hero, StruckArea area);

    /**
     * {@code mob} charged into {@code tile}, which may be off the level. Returns whether that broke something.
     */
    boolean charged(World world, HitResolver hits, Entity mob, GridPoint2 tile);
}
