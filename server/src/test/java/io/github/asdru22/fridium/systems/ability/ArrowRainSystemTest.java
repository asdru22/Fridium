package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

class ArrowRainSystemTest {
    private static final float RADIUS = 2;
    private static final Level LEVEL = Level.parse(Collections.nCopies(11, ".".repeat(11)).toArray(String[]::new));
    private final World world = new World().addSystem(new ArrowRainSystem(LEVEL, new SplittableRandom(1)));
    private final Entity shooter = world.spawn();

    private Entity rain(int arrows) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(5, 5, Level.FLOOR_H))
            .addComponent(ArrowRainComponent.class,
                new ArrowRainComponent(shooter, arrows, 0.25f, 0, new Hit(10, false, Hit.Kind.RANGED)))
            .addComponent(AreaComponent.class, new AreaComponent(RADIUS, AreaLook.DANGER));
    }

    private List<Entity> arrows() {
        var arrows = new ArrayList<Entity>();
        world.eachEntity(ProjectileComponent.class, (e, p) -> arrows.add(e));
        return arrows;
    }

    @Test
    void dropsOneArrowEveryIntervalThenLeaves() {
        var rain = rain(3);
        world.update(0);
        assertEquals(1, arrows().size());
        world.update(0.25f);
        assertEquals(2, arrows().size());
        world.update(1);
        assertEquals(3, arrows().size(), "no more than it holds");
        assertTrue(world.contains(rain), "stays while the last arrow falls");
        world.update(2);
        assertFalse(world.contains(rain));
    }

    @Test
    void everyArrowLandsInsideTheCircle() {
        rain(20);
        world.update(100);
        assertEquals(20, arrows().size());
        float gravity = Projectiles.ARROW.gravity();
        for (var arrow : arrows()) {
            var pos = arrow.getComponent(TransformComponent.class).orElseThrow().pos;
            var vel = arrow.getComponent(VelocityComponent.class).orElseThrow().v;
            float drop = pos.z - Level.FLOOR_H, speed = -vel.z;
            float time = ((float) Math.sqrt(speed * speed + 2 * gravity * drop) - speed) / gravity;
            float f = pos.x + vel.x * time - 5, g = pos.y + vel.y * time - 5;
            assertTrue(Math.hypot(f, g) <= RADIUS + 1e-3, f + ", " + g);
            assertSame(shooter, arrow.getComponent(ProjectileComponent.class).orElseThrow().shooter);
        }
    }
}
