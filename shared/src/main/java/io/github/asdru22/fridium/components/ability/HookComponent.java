package io.github.asdru22.fridium.components.ability;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.ControlComponent;

/**
 * A grappling hook its hero threw, on its rope: it flies out, then pulls the hero to where it got, or comes back if the
 * hero has no way to go there. {@link io.github.asdru22.fridium.systems.ability.HookSystem} runs it and removes this
 * component when it is over. Server side.
 */
public final class HookComponent implements ControlComponent {
    /**
     * How high over the ground the hook flies and the hero holds its rope, in blocks: over what is walked up
     * ({@link io.github.asdru22.fridium.physics.Collision#STEP_UP}), so it only meets blocks that would stop the hero.
     */
    public static final float HEIGHT = 0.6f;
    /**
     * Unit vector it was thrown along, on the f and g axes.
     */
    public final Vector2 dir;
    /**
     * Tiles it flies along the floor at most: to the cursor, or as far as it reaches.
     */
    public final float reach;
    /**
     * Where it flies to: the side of the block it will hold, or where it comes down. Null until it is on its way.
     */
    public Vector3 end;
    /**
     * The tile whose block it will hold; null when it finds none.
     */
    public GridPoint2 tile;
    /**
     * Tiles from the middle of {@link #tile} to the side of that block.
     */
    public float half;
    /**
     * Tiles from where it was thrown to {@link #end}.
     */
    public float length;
    /**
     * How much of the way to {@link #end} it is from its hero, from 0 to 1.
     */
    public float out;
    public Phase phase = Phase.OUT;
    /**
     * Where the hook is now; null until it is on its way.
     */
    public Vector3 head;

    public HookComponent(Vector2 dir, float reach) {
        this.dir = dir;
        this.reach = reach;
    }

    public enum Phase {
        OUT, PULLING, BACK
    }
}
