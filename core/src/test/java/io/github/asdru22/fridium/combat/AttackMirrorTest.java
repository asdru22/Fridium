package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackMirrorTest {
    private final StatsComponent stats = new StatsComponent().with(Stat.ATTACK_SPEED, 2);

    @Test
    void startsTheSameCooldownAsTheServer() {
        var attacker = new World().spawn().addComponent(StatsComponent.class, stats);
        var server = new AttackClock();
        server.pressed = true;
        assertTrue(Combat.startAttack(attacker, server, new Vector2(1, 0), CombatRecord.NONE));

        var mirror = new AttackMirror();
        Combat.cooldown(stats).ifPresent(mirror::click);
        mirror.tick(server.timer / 2);

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
        mirror.tick(server.timer / 2);
        assertEquals(1, mirror.readiness());
    }

    @Test
    void dropsAClickDuringTheCooldown() {
        var mirror = new AttackMirror();
        Combat.cooldown(stats).ifPresent(mirror::click);
        mirror.tick(0.25f);
        Combat.cooldown(stats).ifPresent(mirror::click);

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
    }

    @Test
    void staysReadyWhenTheHeroCannotAttack() {
        var mirror = new AttackMirror();
        Combat.cooldown(new StatsComponent()).ifPresent(mirror::click);

        assertEquals(1, mirror.readiness());
    }
}
