package io.github.asdru22.fridium.physics;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.content.heroes.HeroDef;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.net.Network;

/**
 * For tests: how high a hero with one jump in the air gets.
 */
public final class DoubleJump {
    private static final Level LEVEL = Level.parse("###", "#P#", "###");

    private DoubleJump() {
    }

    /**
     * Blocks above the ground at most, whenever the second jump is made.
     */
    public static float peak() {
        float peak = 0;
        for (int second = 1; second < 60; second++) {
            var pos = new Vector3(1, 1, Level.FLOOR_H);
            var vel = new Vector3();
            var air = new AirJumps();
            var params = new Movement.Params(0, HeroDef.JUMP_STRENGTH, 1, GravityComponent.ACTOR);
            for (int tick = 0; tick <= second || air.used > 0 && tick < 120; tick++) {
                Movement.step(LEVEL, pos, vel, 0, 0, tick == 0 || tick == second, air, null, Network.TICK, params);
                peak = Math.max(peak, pos.z - Level.FLOOR_H);
            }
        }
        return peak;
    }
}
