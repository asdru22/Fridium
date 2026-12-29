package io.github.asdru22.fridium.inventory;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.PlayerIds;
import io.github.asdru22.fridium.content.heroes.Heroes;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.stats.Stat;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Coin;
import io.github.asdru22.fridium.systems.inventory.CoinPickupSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CoinPickupSystemTest {
    private static final int PILE_ID = 9;
    /**
     * Open floor, with a wall at tile (2, 1).
     */
    private static final Level LEVEL = Level.parse(
        ".....",
        "..#..",
        "....P");
    private final List<int[]> taken = new ArrayList<>();
    private final World world = new World()
        .addSystem(new CoinPickupSystem(LEVEL, (connection, pile, amount) -> taken.add(new int[]{connection, pile, amount})));

    private Entity hero(int connection, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(connection))
            .addComponent(StatsComponent.class, Heroes.PALADIN.stats().newStats());
    }

    /**
     * Coins for {@code connection} lying at (f, g), already landed: no velocity or gravity system runs here.
     */
    private Entity pile(int connection, float f, float g, int amount) {
        return Coin.popOutFor(world, amount, new Vector3(f, g, Level.FLOOR_H), 0, 0, Integer.toString(connection),
                PlayerIds.byConnection())
            .addComponent(NetIdComponent.class, new NetIdComponent(PILE_ID));
    }

    @Test
    void walkingOverCoinsTakesThemAfterTheDelay() {
        hero(1, 0, 0);
        var pile = pile(1, 0.1f, 0, 3);
        world.update(0.1f);
        assertTrue(world.contains(pile), "delay not over");
        world.update(0.5f);
        assertFalse(world.contains(pile));
        assertEquals(1, taken.size());
        assertArrayEquals(new int[]{1, PILE_ID, 3}, taken.getFirst());
    }

    @Test
    void onlyTheOwningPlayersHeroTakesCoins() {
        hero(2, 0, 0);
        var pile = pile(1, 0, 0, 3);
        world.update(1f);
        assertTrue(world.contains(pile), "another player's hero stands on it");
        assertTrue(taken.isEmpty());
        hero(1, 0, 0);
        world.update(0.1f);
        assertFalse(world.contains(pile));
        assertEquals(1, taken.getFirst()[0]);
    }

    @Test
    void coinsOutOfTouchOrUnderADyingHeroStay() {
        hero(1, 0, 2);
        hero(1, 0, 0).addComponent(DyingComponent.class, new DyingComponent());
        var pile = pile(1, 0, 0, 3);
        world.update(1f);
        assertTrue(world.contains(pile));
        assertTrue(taken.isEmpty());
    }

    @Test
    void coinsAreTakenFromFartherThanTheFootprint() {
        hero(1, 0, 0);
        var pile = pile(1, 0.8f, 0, 3);
        world.update(1f);
        assertFalse(world.contains(pile));
    }

    @Test
    void thePickupRangeStatSetsHowFarCoinsAreTakenFrom() {
        hero(1, 0, 0).addComponent(StatsComponent.class, new StatsComponent().with(Stat.COIN_PICKUP_RANGE, 2));
        var near = pile(1, 1.9f, 0, 3);
        var far = pile(1, 2.1f, 0, 3);
        world.update(1f);
        assertFalse(world.contains(near));
        assertTrue(world.contains(far));
    }

    @Test
    void coinsAreNotTakenThroughAWall() {
        // In reach, but the line between them cuts the wall's corner.
        hero(1, 1.3f, 1.3f);
        var pile = pile(1, 2f, 1.75f, 3);
        world.update(1f);
        assertTrue(world.contains(pile), "the wall at (2, 1) is between them");
        assertTrue(taken.isEmpty());
        hero(1, 1.3f, 1.9f);
        world.update(0.1f);
        assertFalse(world.contains(pile), "taken from beside the wall");
    }
}
