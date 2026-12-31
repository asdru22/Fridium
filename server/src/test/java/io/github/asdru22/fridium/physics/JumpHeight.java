package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.net.Network;

/**
 * For tests: how high above the ground a hero gets, in blocks.
 */
public final class JumpHeight {
    private static final Level LEVEL = Level.parse("###", "#P#", "###");

    private JumpHeight() {
    }

    /**
     * With a normal jump.
     */
    public static float single() {
        return peak(Integer.MAX_VALUE);
    }

    /**
     * At most with a second jump in the air, whenever that is made.
     */
    public static float twice() {
        float peak = 0;
        for (int second = 1; second < 60; second++) peak = Math.max(peak, peak(second));
        return peak;
    }

    /**
     * With the second jump at tick {@code second}.
     */
    private static float peak(int second) {
        float peak = 0;
        var pos = new Vector3(1, 1, Level.FLOOR_H);
        var vel = new Vector3();
        var air = new AirJumps();
        var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, 1, GravityComponent.ACTOR, Hitbox.ACTOR);
        for (int tick = 0; tick < 120; tick++) {
            Movement.step(LEVEL, pos, vel, 0, 0, tick == 0 || tick == second, air, null, Network.TICK, params);
            peak = Math.max(peak, pos.z - Level.FLOOR_H);
        }
        return peak;
    }
}
