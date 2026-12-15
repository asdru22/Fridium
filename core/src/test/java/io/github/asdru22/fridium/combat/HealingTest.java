package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HealingTest {
    private final Entity target = new World().spawn()
        .addComponent(HealthComponent.class, new HealthComponent(100));

    private HealthComponent health() {
        return target.getComponent(HealthComponent.class).orElseThrow();
    }

    private double recorded() {
        return target.getComponent(HealsTakenComponent.class).map(h -> h.amount).orElse(0.0);
    }

    @Test
    void clampsToMaximumAndRecordsOnlyWhatWasHealed() {
        health().hurt(10);
        Healing.heal(target, 25);
        assertEquals(100, health().current());
        assertEquals(10, recorded());
    }

    @Test
    void healsOfOneTickAddUp() {
        health().hurt(50);
        Healing.heal(target, 5);
        Healing.heal(target, 7);
        assertEquals(12, recorded());
    }

    @Test
    void fullHealthRecordsNothing() {
        Healing.heal(target, 5);
        assertFalse(target.hasComponent(HealsTakenComponent.class));
    }

    @Test
    void theDeadStayDead() {
        health().hurt(100);
        Healing.heal(target, 5);
        assertTrue(health().isDead());
        assertEquals(0, recorded());
    }
}
