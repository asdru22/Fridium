package io.github.asdru22.fridium.systems.progression;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.combat.DamageLedgerComponent;
import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.progression.XpDrop;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class XpRewardSystemTest {
    private final Map<Integer, Integer> earned = new HashMap<>();
    private final World world = new World()
        .addSystem(new XpRewardSystem(new SplittableRandom(1), (connection, amount, at) -> earned.merge(connection, amount, Integer::sum)));

    private Entity mob(int xp) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0))
            .addComponent(XpDropComponent.class, new XpDropComponent(new XpDrop(xp, xp)));
    }

    private static Entity hurtBy(Entity mob, int connection, double damage) {
        mob.getOrAdd(DamageLedgerComponent.class, DamageLedgerComponent::new).record(connection, damage);
        return mob;
    }

    private static void kill(Entity mob) {
        mob.addComponent(DyingComponent.class, new DyingComponent());
    }

    @Test
    void xpIsSplitEvenlyWhateverDamageEachDealt() {
        var orc = mob(90);
        hurtBy(orc, 1, 55);
        hurtBy(orc, 2, 1);
        hurtBy(orc, 3, 0);
        kill(orc);
        world.update(0.1f);
        assertEquals(Map.of(1, 30, 2, 30, 3, 30), earned);
    }

    @Test
    void aPlayerWhoLeftTakesNoShareFromTheOthers() {
        var world = new World().addSystem(new XpRewardSystem(new SplittableRandom(1), new XpRewardSystem.Listener() {
            @Override
            public void gainXp(int connection, int amount, Vector3 at) {
                earned.merge(connection, amount, Integer::sum);
            }

            @Override
            public boolean playing(int connection) {
                return connection != 2;
            }
        }));
        var orc = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0))
            .addComponent(XpDropComponent.class, new XpDropComponent(new XpDrop(10, 10)));
        hurtBy(orc, 1, 5);
        hurtBy(orc, 2, 5);
        kill(orc);
        world.update(0.1f);
        assertEquals(Map.of(1, 10), earned);
    }

    @Test
    void playersWhoLandedNoHitGetNothing() {
        var orc = mob(10);
        hurtBy(orc, 1, 30);
        kill(orc);
        world.update(0.1f);
        assertEquals(Map.of(1, 10), earned);
    }

    @Test
    void aMobNobodyHurtGivesNothing() {
        kill(mob(10));
        world.update(0.1f);
        assertTrue(earned.isEmpty());
    }

    @Test
    void givenOnceAndOnlyWhenDying() {
        var orc = mob(10);
        hurtBy(orc, 1, 5);
        world.update(0.1f);
        assertTrue(earned.isEmpty(), "still alive");
        kill(orc);
        world.update(0.1f);
        world.update(0.1f);
        assertEquals(Map.of(1, 10), earned);
    }

    @Test
    void theFactorScalesTheRollBeforeTheSplit() {
        var orc = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0))
            .addComponent(XpDropComponent.class, new XpDropComponent(new XpDrop(1, 1), 3.4));
        hurtBy(orc, 1, 1);
        hurtBy(orc, 2, 1);
        kill(orc);
        world.update(0.1f);
        // 1 times 3.4 rounds to 3, split in two 1.5, rounded up. Unscaled, each would get 1.
        assertEquals(Map.of(1, 2, 2, 2), earned);
    }
}
