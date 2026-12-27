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
        Combat.cooldown(stats).ifPresent(seconds -> mirror.click(seconds, 1));
        mirror.tick(server.timer / 2);

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
        mirror.tick(server.timer / 2);
        assertEquals(1, mirror.readiness());
    }

    @Test
    void dropsAClickDuringTheCooldown() {
        var mirror = new AttackMirror();
        Combat.cooldown(stats).ifPresent(seconds -> mirror.click(seconds, 1));
        mirror.tick(0.25f);
        Combat.cooldown(stats).ifPresent(seconds -> mirror.click(seconds, 2));

        assertEquals(0.5f, mirror.readiness(), 1e-6f);
    }

    @Test
    void staysReadyWhenTheHeroCannotAttack() {
        var mirror = new AttackMirror();
        Combat.cooldown(new StatsComponent()).ifPresent(seconds -> mirror.click(seconds, 1));

        assertEquals(1, mirror.readiness());
    }

    @Test
    void theServersAnswerChangesTheWait() {
        var mirror = new AttackMirror();
        mirror.click(1, 5);
        mirror.tick(0.25f);
        mirror.answer(4, 2, 0.6f);
        assertEquals(0.25f, mirror.readiness(), 1e-6f, "the server did not get the click yet");

        mirror.answer(5, 5, 0.5f);
        assertEquals(0.5f, mirror.readiness(), 1e-6f, "the wait is 0.5 s in all, 0.25 s of it over");
        mirror.answer(6, 5, 0.5f);
        assertEquals(0.5f, mirror.readiness(), 1e-6f, "the same answer again changes nothing");
        mirror.answer(7, 5, 0);
        assertEquals(1, mirror.readiness(), "a kill made the next one ready");
    }

    @Test
    void aRefusedClickCoolsNothingDown() {
        var mirror = new AttackMirror();
        mirror.click(1, 5);
        mirror.answer(5, 2, 0.8f);
        assertEquals(1, mirror.readiness());
    }

    @Test
    void anAttackThatWasThoughtImpossibleCoolsDownToo() {
        var mirror = new AttackMirror();
        mirror.answer(3, 3, 0.5f);
        assertEquals(0, mirror.readiness(), 1e-6f);
        mirror.tick(0.25f);
        mirror.answer(4, 3, 0.5f);
        assertEquals(0.5f, mirror.readiness(), 1e-6f);
    }
}
