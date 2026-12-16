package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AttackMirrorTest {
    private final StatsComponent stats = new StatsComponent().with(Stat.ATTACK_SPEED, 2);

    @Test
    void startsTheSameCooldownAsTheServer() {
        var attacker = new World().spawn().addComponent(StatsComponent.class, stats);
        var server = new AttackClock();
        server.pressed = true;
        assertTrue(Combat.startAttack(attacker, server, new Vector2(1, 0)));

        var mirror = new AttackMirror();
        mirror.click(Combat.cooldown(stats));
        mirror.tick(server.timer / 2);

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
        mirror.tick(server.timer / 2);
        assertEquals(1, mirror.readiness());
    }

    @Test
    void dropsAClickDuringTheCooldown() {
        var mirror = new AttackMirror();
        mirror.click(Combat.cooldown(stats));
        mirror.tick(0.25f);
        mirror.click(Combat.cooldown(stats));

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
    }

    @Test
    void staysReadyWhenTheHeroCannotAttack() {
        var mirror = new AttackMirror();
        mirror.click(Combat.cooldown(new StatsComponent()));

        assertEquals(1, mirror.readiness());
    }
}
