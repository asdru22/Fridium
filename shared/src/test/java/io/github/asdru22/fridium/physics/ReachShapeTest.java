package io.github.asdru22.fridium.physics;

import io.github.asdru22.fridium.physics.ReachShape.Oval;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReachShapeTest {
    @Test
    void aSphereReachesAsFarUpAsAlongTheFloor() {
        var sphere = new Sphere(5);
        assertTrue(sphere.reaches(new Gap(5, 0)));
        assertTrue(sphere.reaches(new Gap(0, 5)));
        assertTrue(sphere.reaches(new Gap(3, 4)));
        assertFalse(sphere.reaches(new Gap(3, 4.1f)));
        assertEquals(5, sphere.width());
        assertEquals(new Sphere(10), sphere.scaled(2));
    }

    @Test
    void anOvalMayBeWideButLowOrNarrowButHigh() {
        var low = new Oval(4, 1);
        assertTrue(low.reaches(new Gap(3.9f, 0)));
        assertFalse(low.reaches(new Gap(0, 1.1f)));
        assertFalse(low.reaches(new Gap(3.9f, 0.9f)), "its corners are round");
        var high = new Oval(1, 4);
        assertTrue(high.reaches(new Gap(0, 3.9f)));
        assertFalse(high.reaches(new Gap(1.1f, 0)));
        assertEquals(1, high.width());
        assertEquals(new Oval(2, 8), high.scaled(2));
    }

    @Test
    void oneOfAnyHeightAsksOnlyForTheFloor() {
        var column = new Oval(2, Float.POSITIVE_INFINITY);
        assertTrue(column.reaches(new Gap(2, 40)));
        assertFalse(column.reaches(new Gap(2.1f, 0)));
    }

    @Test
    void noReachIsNoShape() {
        assertThrows(IllegalArgumentException.class, () -> new Sphere(0));
        assertThrows(IllegalArgumentException.class, () -> new Oval(1, 0));
    }
}
