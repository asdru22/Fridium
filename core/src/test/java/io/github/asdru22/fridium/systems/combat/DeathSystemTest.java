package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.RangedAttackComponent;
import io.github.asdru22.fridium.components.control.MouseAimComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.physics.JumpComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DeathSystemTest {
    @Test
    void dyingTakesEveryControlAndKeepsTheBody() {
        var world = new World().addSystem(new DeathSystem());
        var health = new HealthComponent(10);
        var e = world.spawn()
            .addComponent(HealthComponent.class, health)
            .addComponent(TransformComponent.class, new TransformComponent(1, 1, 0))
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent(4))
            .addComponent(JumpComponent.class, new JumpComponent(9))
            .addComponent(RangedAttackComponent.class, new RangedAttackComponent(null))
            .addComponent(MouseAimComponent.class, new MouseAimComponent());

        world.update(0.1f);
        assertFalse(e.hasComponent(DyingComponent.class), "alive");
        assertTrue(e.hasComponent(WasdMovementComponent.class));

        health.hurt(10);
        world.update(0.1f);
        assertTrue(e.hasComponent(DyingComponent.class));
        assertTrue(e.hasComponent(TransformComponent.class));
        assertTrue(e.hasComponent(HealthComponent.class));
        assertFalse(e.hasComponent(WasdMovementComponent.class));
        assertFalse(e.hasComponent(JumpComponent.class));
        assertFalse(e.hasComponent(RangedAttackComponent.class));
        assertFalse(e.hasComponent(MouseAimComponent.class));
    }

    @Test
    void theBodyStaysUntilTheDyingAnimationEnds() {
        var world = new World().addSystem(new DeathSystem());
        var health = new HealthComponent(10);
        var e = world.spawn().addComponent(HealthComponent.class, health);
        health.hurt(10);
        world.update(0.1f);

        world.update(DyingComponent.DURATION / 2);
        assertTrue(world.contains(e));
        world.update(DyingComponent.DURATION);
        assertFalse(world.contains(e));
    }

    @Test
    void dyingStopsWalkingAndRisingButNotFalling() {
        var world = new World().addSystem(new DeathSystem());
        var rising = new VelocityComponent();
        rising.v.set(3, 2, 5);
        var falling = new VelocityComponent();
        falling.v.set(3, 2, -5);
        for (var velocity : new VelocityComponent[]{rising, falling}) {
            var health = new HealthComponent(10);
            health.hurt(10);
            world.spawn()
                .addComponent(HealthComponent.class, health)
                .addComponent(VelocityComponent.class, velocity);
        }
        world.update(0.1f);

        assertEquals(0, rising.v.len(), 0);
        assertEquals(-5, falling.v.z, 0);
        assertEquals(0, falling.v.x, 0);
    }
}
