package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Chasers push each other apart, yet a pack must get through an opening only one of them fits in.
 */
class ChaseThroughGapTest {
    /**
     * Grass cut in two by a wall nobody gets over at 4 on the g axis, open only at 5 on the f axis.
     */
    private static final Level LEVEL = walled();
    private static final float TICK = 1 / 60f, SECONDS = 15;
    /**
     * Tiles on the g axis past which an orc is through.
     */
    private static final float THROUGH = 4.6f;

    private static Level walled() {
        var level = Level.builder(11, 9);
        for (int f = 0; f < 11; f++) for (int g = 0; g < 9; g++)
            level.column(f, g, g == 4 && f != 5 ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER) : Blocks.stack(Blocks.GRASS));
        return level.build();
    }

    /**
     * How many of the orcs that start at {@code starts} are through the gap in time, the hero standing behind it.
     */
    private static long through(List<Vector2> starts) {
        var world = new World().addSystem(new AggroSystem()).addSystem(new ChaseSystem(NavGrid.of(LEVEL))).addSystem(new HopSystem(LEVEL))
            .addSystem(new PhysicsSystem(LEVEL));
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(5, 7, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        var orcs = new ArrayList<Vector3>();
        for (var at : starts) orcs.add(EnemySpawner.spawn(world, Enemies.ORC, at.x, at.y)
            .getComponent(TransformComponent.class).orElseThrow().pos);
        for (float t = 0; t < SECONDS; t += TICK) world.update(TICK);
        return orcs.stream().filter(orc -> orc.y > THROUGH).count();
    }

    @Test
    void twoOrcsDoNotHoldEachOtherOff() {
        assertEquals(2, through(List.of(new Vector2(3.5f, 0.5f), new Vector2(2, 3))));
        assertEquals(2, through(List.of(new Vector2(4, 2), new Vector2(6, 2))), "as near as each other");
    }

    @Test
    void aPackGetsThroughWhereverItStarts() {
        var rng = new SplittableRandom(1);
        for (int pack = 0; pack < 60; pack++) {
            var starts = new ArrayList<Vector2>();
            int size = 2 + pack % 3;
            for (int i = 0; i < size; i++)
                starts.add(new Vector2((float) rng.nextDouble(2, 8), (float) rng.nextDouble(1, 3)));
            assertEquals(size, through(starts), "from " + starts);
        }
    }
}
