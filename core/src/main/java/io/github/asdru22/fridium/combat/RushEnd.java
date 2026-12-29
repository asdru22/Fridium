package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.GridPoint2;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.level.LevelChanger;

/**
 * What a {@link Rush} does when it stops, such as hurting the rusher that hit a pillar. Shared by every mob with that
 * rush, so an implementation keeps nothing between calls.
 */
@FunctionalInterface
public interface RushEnd {
    /**
     * It just stops.
     */
    RushEnd NOTHING = stop -> {
    };

    /**
     * The rush ran its length or into something. Not called for one interrupted while it wound up, nor for a mob that
     * died. The mob is already free to act again, its cooldown running: to hold it longer, give it a
     * {@link io.github.asdru22.fridium.components.ai.CommittedComponent} here and take it away later. Called outside
     * {@link World} iteration, so it may spawn entities.
     */
    void ended(Stop stop);

    /**
     * @param changer what the level is changed with, such as to bring down a pillar
     * @param mob     who rushed, alive, standing where it stopped
     * @param ranInto the tile that stopped it: a wall, a pillar or a ledge it cannot hop, for the implementation to tell
     *                apart; null if it ran its length
     */
    record Stop(World world, Level level, LevelChanger changer, HitResolver hits, Entity mob, GridPoint2 ranInto) {
    }
}
