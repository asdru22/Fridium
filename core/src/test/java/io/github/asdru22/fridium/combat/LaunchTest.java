package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.AimComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LaunchTest {
    private static final float SPEED = 20, RANGE = 15;

    private static AimComponent aim(float f, float ground) {
        var aim = new AimComponent();
        aim.target.set(f, 1);
        aim.ground = ground;
        return aim;
    }

    @Test
    void aShotPassesATargetAtAnotherHeightAsHighAboveItsGroundAsOnFlatGround() {
        var feet = new Vector3(1, 1, 3);
        var start = Launch.start(feet, new Vector2(1, 0));
        for (float ground : new float[]{1, 3, 4}) {
            float tilt = Launch.tilt(feet, aim(6, ground), SPEED, RANGE);
            float seconds = (6 - start.x) / SPEED;
            assertEquals(ground + Launch.HEIGHT, start.z + tilt * seconds, 1e-4);
        }
    }

    @Test
    void aTargetRightBesideTheShooterDoesNotSendTheShotStraightUp() {
        assertTrue(Launch.tilt(new Vector3(1, 1, 1), aim(1.01f, 2), SPEED, RANGE) < 2 * SPEED);
    }
}
