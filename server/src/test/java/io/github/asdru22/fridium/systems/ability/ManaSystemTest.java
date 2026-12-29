package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ManaSystemTest {
    @Test
    void refillsByRegenPerSecondUpToTheMaximum() {
        var world = new World().addSystem(new ManaSystem());
        var mana = new ManaComponent(100);
        assertTrue(mana.spend(50));
        world.spawn()
            .addComponent(ManaComponent.class, mana)
            .addComponent(StatsComponent.class, new StatsComponent().with(Stat.MANA_REGEN, 5));

        world.update(2);
        assertEquals(60, mana.current(), 1e-9);
        world.update(100);
        assertEquals(100, mana.current(), 1e-9);
    }
}
