package io.github.asdru22.fridium.components.ai;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ecs.Component;

/**
 * Chases the {@link io.github.asdru22.fridium.components.control.PlayerComponent} once it comes within {@code aggroRange} tiles, and gives up when it gets farther than
 * {@code loseRange}; the gap between the two keeps the enemy from flickering between idle and chasing at the edge.
 * It stops {@code stopDistance} tiles from the player. {@link io.github.asdru22.fridium.systems.ai.ChaseSystem} drives
 * it; the path fields are that system's state.
 */
public final class ChaseAIComponent implements Component {
    public final float speed;
    public final float aggroRange;
    public final float loseRange;
    public final float stopDistance;
    /**
     * Points to walk through, from {@link io.github.asdru22.fridium.ai.NavGrid#findPath}.
     */
    public final Array<Vector2> path = new Array<>();
    /**
     * The player's tile when the path was last computed.
     */
    public final GridPoint2 pathGoal = new GridPoint2(Integer.MIN_VALUE, Integer.MIN_VALUE);
    public boolean chasing;
    /**
     * Whether it walks closer than {@link #stopDistance} while it cannot see its foe, as one that shoots must.
     */
    public boolean keepsSight;
    /**
     * Index in {@link #path} of the waypoint being walked to.
     */
    public int next;
    /**
     * Seconds until the path is computed again, even if the player stays on the same tile.
     */
    public float repathTimer;

    public ChaseAIComponent(float speed, float aggroRange, float loseRange, float stopDistance) {
        if (loseRange < aggroRange) throw new IllegalArgumentException("loseRange must be at least aggroRange");
        this.speed = speed;
        this.aggroRange = aggroRange;
        this.loseRange = loseRange;
        this.stopDistance = stopDistance;
    }

    public void clearPath() {
        path.clear();
        next = 0;
        pathGoal.set(Integer.MIN_VALUE, Integer.MIN_VALUE);
    }
}
