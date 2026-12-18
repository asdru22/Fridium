package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.ability.TimeStoppedComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.ClientConnectionComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link Combat#startAttack} with a weapon that costs mana ({@link Stat#ATTACK_MANA_COST}), as a staff's attacks do.
 */
class AttackManaTest {
    private static final int CONNECTION = 7;

    private final double[] spent = new double[1];
    private final CombatRecord record = new CombatRecord() {
        @Override
        public void manaSpent(int connection, double amount) {
            assertEquals(CONNECTION, connection);
            spent[0] += amount;
        }
    };

    private static Entity caster(double mana) {
        var stats = new StatsComponent().with(Stat.ATTACK_SPEED, 1).with(Stat.ATTACK_MANA_COST, 8);
        var caster = new World().spawn()
            .addComponent(StatsComponent.class, stats)
            .addComponent(ManaComponent.class, new ManaComponent(20))
            .addComponent(ClientConnectionComponent.class, new ClientConnectionComponent(CONNECTION));
        caster.getComponent(ManaComponent.class).orElseThrow().set(mana);
        return caster;
    }

    private boolean attack(Entity caster) {
        var clock = new AttackClock();
        clock.pressed = true;
        return Combat.startAttack(caster, clock, new Vector2(1, 0), record);
    }

    private static double mana(Entity caster) {
        return caster.getComponent(ManaComponent.class).orElseThrow().current();
    }

    @Test
    void spendsTheCostAndCountsIt() {
        var caster = caster(20);
        assertTrue(attack(caster));
        assertEquals(12, mana(caster), 1e-9);
        assertEquals(8, spent[0], 1e-9);
    }

    @Test
    void refusesWithTooLittleMana() {
        var caster = caster(5);
        assertFalse(attack(caster));
        assertEquals(5, mana(caster), 1e-9);
        assertEquals(0, spent[0]);
        assertFalse(Combat.canPayAttack(caster, caster.getComponent(StatsComponent.class).orElseThrow()));
    }

    @Test
    void isFreeWhileTimeStandsStill() {
        var caster = caster(5);
        caster.addComponent(TimeStoppedComponent.class, new TimeStoppedComponent());
        assertTrue(attack(caster), "mana cannot refill in the lobby, so attacks there must not need it");
        assertEquals(5, mana(caster), 1e-9);
        assertEquals(0, spent[0]);
    }
}
