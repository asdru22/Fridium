package io.github.asdru22.fridium.combat;

import io.github.asdru22.fridium.components.combat.HealsTakenComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.UnhealableComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HealingTest {
    private static final int HEALER = 7;
    private double credited;
    private final Healing healing = new Healing(new CombatRecord() {
        @Override
        public void healed(int connection, double amount) {
            assertEquals(HEALER, connection);
            credited += amount;
        }
    });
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
        healing.heal(null, target, 25);
        assertEquals(100, health().current());
        assertEquals(10, recorded());
    }

    @Test
    void healsOfOneTickAddUp() {
        health().hurt(50);
        healing.heal(null, target, 5);
        healing.heal(null, target, 7);
        assertEquals(12, recorded());
    }

    @Test
    void fullHealthRecordsNothing() {
        healing.heal(null, target, 5);
        assertFalse(target.hasComponent(HealsTakenComponent.class));
    }

    @Test
    void theDeadStayDead() {
        health().hurt(100);
        healing.heal(null, target, 5);
        assertTrue(health().isDead());
        assertEquals(0, recorded());
    }

    @Test
    void theUnhealableStayHurt() {
        target.addComponent(UnhealableComponent.class, new UnhealableComponent());
        health().hurt(50);
        healing.heal(null, target, 5);
        assertEquals(50, health().current());
        assertEquals(0, recorded());
    }

    @Test
    void whatWasHealedIsCreditedToTheHealersPlayer() {
        var healer = new World().spawn()
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(HEALER));
        health().hurt(10);
        healing.heal(healer, target, 25);
        healing.heal(healer, target, 25);
        assertEquals(10, credited);
    }

    @Test
    void aHealByNobodyIsCreditedToNobody() {
        health().hurt(10);
        healing.heal(null, target, 5);
        assertEquals(0, credited);
        assertEquals(5, recorded());
    }
}
