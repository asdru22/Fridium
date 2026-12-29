package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.combat.dashes.Passing;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.InvulnerableComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class DashSystemTest {
    private static final Level LEVEL = Level.parse(
        "P....",
        ".....");
    private final World world = new World()
        .addSystem(new DashSystem(LEVEL, new HitResolver(new SplittableRandom(1))));
    private final VelocityComponent velocity = new VelocityComponent();
    private final DashComponent dash =
        new DashComponent(new Vector2(1, 0), 10, 0.2f,
            new Passing(new DashBlow(new Hit(10, false, Hit.Kind.MELEE), 0)), 0);
    private final Entity dasher = actor(Team.HEROES, 1)
        .addComponent(VelocityComponent.class, velocity)
        .addComponent(DashComponent.class, dash);

    @Test
    void theTimeLeftIsWhatItGoesOnToMove() {
        float tick = 1 / 60f;
        world.update(tick);
        int left = Math.round(dash.timeLeft(tick) / tick), moved = 0;
        for (world.update(tick); velocity.v.x > 0; world.update(tick)) moved++;
        assertEquals(moved, left);
    }

    private Entity actor(Team team, float f) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, 0, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(team));
    }

    private static double health(Entity e) {
        return e.getComponent(HealthComponent.class).orElseThrow().current();
    }

    @Test
    void movesAtTheDashSpeedThenStops() {
        world.update(0.1f);
        assertEquals(10, velocity.v.x);
        world.update(0.1f);
        world.update(0.1f);
        assertFalse(dasher.hasComponent(DashComponent.class));
        assertEquals(0, velocity.v.x);
    }

    @Test
    void hitsEachFoeItPassesOnceAndNoAlly() {
        var foe = actor(Team.MONSTERS, 1.5f);
        var ally = actor(Team.HEROES, 1.4f);
        var farFoe = actor(Team.MONSTERS, 3);

        world.update(0.05f);
        foe.removeComponent(InvulnerableComponent.class);
        world.update(0.05f);

        assertEquals(90, health(foe));
        assertEquals(100, health(ally));
        assertEquals(100, health(farFoe));
    }

    @Test
    void aDeadDasherStops() {
        var foe = actor(Team.MONSTERS, 1.5f);
        dasher.getComponent(HealthComponent.class).orElseThrow().hurt(100);
        world.update(0.05f);
        assertFalse(dasher.hasComponent(DashComponent.class));
        assertEquals(100, health(foe));
    }

    @Test
    void kicksUpDustOnlyOnTheFloor() {
        world.update(0.05f);
        assertTrue(dash.dust);
        dasher.getComponent(TransformComponent.class).orElseThrow().pos.z += 1;
        world.update(0.05f);
        assertFalse(dash.dust);
    }
}
