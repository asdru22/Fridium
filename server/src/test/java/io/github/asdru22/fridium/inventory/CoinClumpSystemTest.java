package io.github.asdru22.fridium.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.inventory.CoinComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.systems.inventory.CoinClumpSystem;
import io.github.asdru22.fridium.systems.inventory.CoinPickupSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CoinClumpSystemTest {
    /**
     * Open floor, with a wall at f = 6 beside all but the row of g = 0, and a block higher at g = 2 for f under 2.
     */
    private static final Level LEVEL = Level.parse(
        "11....#..",
        "......#..",
        "........P");
    private final World world = new World()
        .addSystem(new CoinClumpSystem(LEVEL))
        .addSystem(new PhysicsSystem(LEVEL))
        .addSystem(new CoinPickupSystem(LEVEL, (connection, pile, amount) -> fail("nobody is here")));

    private Entity pile(int player, float f, float g, int amount) {
        return Coin.popOutFor(world, amount, new Vector3(f, g, Level.FLOOR_H), 0, 0, Integer.toString(player),
            PlayerIds.byConnection());
    }

    private void pass(float seconds) {
        for (int i = 0; i < seconds * 60; i++) world.update(1 / 60f);
    }

    private static int amount(Entity pile) {
        return pile.getComponent(CoinComponent.class).orElseThrow().amount;
    }

    private static Vector3 at(Entity pile) {
        return pile.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    @Test
    void smallerPilesSlideToTheLargestNearThem() {
        var small = pile(1, 0, 0, 1);
        var large = pile(1, 2, 0, 5);
        var middle = pile(1, 2, 2, 3);
        pass(3);
        assertFalse(world.contains(small));
        assertFalse(world.contains(middle));
        assertEquals(9, amount(large));
        assertEquals(2, at(large).x, 1e-3, "the largest stays where it fell");
        assertEquals(0, at(large).y, 1e-3);
    }

    @Test
    void pilesAlikeBecomeOne() {
        var first = pile(1, 0, 0, 2);
        var second = pile(1, 1, 0, 2);
        pass(2);
        assertTrue(world.contains(first));
        assertFalse(world.contains(second));
        assertEquals(4, amount(first));
    }

    @Test
    void theySlideRatherThanJump() {
        pile(1, 0, 0, 5);
        var small = pile(1, 2, 0, 1);
        pass(0.55f);
        assertTrue(world.contains(small));
        assertTrue(at(small).x > 0.5f && at(small).x < 1.95f, "on its way at " + at(small).x);
    }

    @Test
    void farOnesStayApart() {
        var one = pile(1, 0, 0, 5);
        var other = pile(1, 3.2f, 0, 1);
        pass(3);
        assertTrue(world.contains(one) && world.contains(other));
        assertEquals(3.2f, at(other).x, 1e-3);
    }

    @Test
    void thoseOfAnotherPlayerStayApart() {
        var one = pile(1, 0, 0, 5);
        var other = pile(2, 1, 0, 1);
        pass(3);
        assertTrue(world.contains(one) && world.contains(other));
        assertEquals(5, amount(one));
        assertEquals(1, amount(other));
    }

    @Test
    void aWallKeepsThemApart() {
        var one = pile(1, 5, 2, 5);
        var other = pile(1, 7, 2, 1);
        pass(3);
        assertTrue(world.contains(one) && world.contains(other));
        assertEquals(7, at(other).x, 1e-3);
    }

    @Test
    void noneSlidesOffALedge() {
        var below = pile(1, 3, 2, 5);
        var above = Coin.popOutFor(world, 1, new Vector3(1, 2, Level.FLOOR_H + 1), 0, 0, "1", PlayerIds.byConnection());
        pass(3);
        assertTrue(world.contains(below) && world.contains(above));
        assertEquals(1, at(above).x, 1e-3);
    }
}
