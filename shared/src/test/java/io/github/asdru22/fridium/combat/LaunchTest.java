package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.control.AimComponent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LaunchTest {
    private static final float SPEED = 20, RANGE = 15;

    private static AimComponent aim(float f, float h, boolean onFloor) {
        var aim = new AimComponent();
        aim.target.set(f, 1, h);
        aim.onFloor = onFloor;
        return aim;
    }

    /**
     * How high a shot from {@code feet} is over f = {@code f}.
     */
    private static float heightAt(float f, Vector3 feet, AimComponent aim, float gravity, float flat) {
        var start = Launch.start(feet, new Vector2(1, 0));
        float seconds = (f - start.x) / SPEED;
        return start.z + Launch.rise(feet, aim, SPEED, RANGE, gravity, flat) * seconds - gravity * seconds * seconds / 2;
    }

    @Test
    void aShotPassesAFloorAtAnotherHeightAsHighAboveItAsOnFlatGround() {
        for (float gravity : new float[]{0, 12}) {
            float flat = heightAt(6, new Vector3(1, 1, 1), aim(6, 1, true), gravity, 2) - 1;
            for (float floor : new float[]{1, 3, 4})
                assertEquals(floor + flat, heightAt(6, new Vector3(1, 1, 3), aim(6, floor, true), gravity, 2), 1e-4);
        }
    }

    @Test
    void aShotAtASideOrACreatureGoesExactlyThere() {
        for (float gravity : new float[]{0, 12})
            for (float h : new float[]{1.5f, 3, 8})
                assertEquals(h, heightAt(6, new Vector3(1, 1, 3), aim(6, h, false), gravity, 2), 1e-4);
    }

    @Test
    void aTargetRightBesideTheShooterDoesNotSendTheShotStraightUp() {
        for (boolean onFloor : new boolean[]{true, false})
            assertTrue(Launch.rise(new Vector3(1, 1, 1), aim(1.01f, 2, onFloor), SPEED, RANGE, 0, 0) < 2 * SPEED);
    }
}
