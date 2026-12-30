package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.ai.AggroComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.combat.StrikeComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.stats.Stat;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class StrikeTargetTest {
    private final World world = new World()
        .addSystem(new StrikeSystem(new SplittableRandom(1), new HitResolver(new SplittableRandom(1))));
    private final Entity orc = EnemySpawner.spawn(world, Enemies.ORC, 5, 5);
    private final StrikeComponent strike = orc.getComponent(StrikeComponent.class).orElseThrow();
    private final Entity first = hero(5 + strike.reach * 0.8f);

    private Entity hero(float f) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, 5, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(1000))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
    }

    private static boolean hurt(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current() < 1000;
    }

    private void finishBlow() {
        for (int i = 0; i < 200 && strike.windingUp(); i++) world.update(1 / 60f);
    }

    @Test
    void theBlowHitsWhomItWasWoundUpAgainst() {
        world.update(1 / 60f);
        assertTrue(strike.windingUp());
        var nearer = hero(5.1f);
        finishBlow();
        assertTrue(hurt(first));
        assertFalse(hurt(nearer), "had no warning");
    }

    @Test
    void aTauntByAnotherCallsTheBlowOff() {
        world.update(1 / 60f);
        var taunter = hero(5.1f);
        var aggro = orc.getOrAdd(AggroComponent.class, () -> new AggroComponent(5));
        aggro.target = taunter;
        aggro.taunted = true;
        world.update(1 / 60f);
        assertFalse(strike.windingUp());
        assertFalse(hurt(first));
    }

    /**
     * As a boss that is enraged does.
     */
    @Test
    void theWaitAfterABlowIsShorterWithCooldownReduction() {
        world.update(1 / 60f);
        finishBlow();
        float usual = strike.timer;
        assertEquals(strike.cooldown, usual, 0.02);
        strike.timer = 0;
        orc.getComponent(StatsComponent.class).orElseThrow().with(Stat.COOLDOWN_REDUCTION, 30);
        world.update(1 / 60f);
        finishBlow();
        assertEquals(0.7f * strike.cooldown, strike.timer, 0.02);
    }
}
