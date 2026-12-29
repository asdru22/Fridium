package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.AbsorbComponent;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AbsorbSystemTest {
    private final World world = new World().addSystem(new AbsorbSystem());

    @Test
    void aShieldIsGoneOnceItsTimeIsOver() {
        var e = world.spawn().addComponent(AbsorbComponent.class, new AbsorbComponent(10, 1));
        world.update(0.75f);
        assertTrue(e.hasComponent(AbsorbComponent.class));
        world.update(0.25f);
        assertFalse(e.hasComponent(AbsorbComponent.class));
    }

    @Test
    void itStaysWhileTimeStandsStill() {
        var e = world.spawn()
            .addComponent(AbsorbComponent.class, new AbsorbComponent(10, 1))
            .addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        world.update(5);
        assertTrue(e.hasComponent(AbsorbComponent.class));
    }
}
