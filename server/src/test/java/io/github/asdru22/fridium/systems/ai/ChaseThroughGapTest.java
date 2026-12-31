package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.blocks.BlockState;
import io.github.asdru22.fridium.content.blocks.Blocks;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.enemies.EnemyDef;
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
        return walled(Blocks.stack(Blocks.GRASS), 5);
    }

    /**
     * That grass, with {@code open} instead of the wall at each of the tiles {@code at} on the f axis.
     */
    private static Level walled(List<BlockState> open, int... at) {
        var level = Level.builder(11, 9);
        for (int f = 0; f < 11; f++) for (int g = 0; g < 9; g++)
            level.column(f, g, g == 4 ? Blocks.stack(Blocks.GRASS, Blocks.WALL, Blocks.BARRIER) : Blocks.stack(Blocks.GRASS));
        for (int f : at) level.column(f, 4, open);
        return level.build();
    }

    /**
     * How many of the orcs that start at {@code starts} are through the gap in time, the hero standing behind it.
     */
    private static long through(List<Vector2> starts) {
        return through(LEVEL, Enemies.ORC, starts);
    }

    private static long through(Level level, EnemyDef mob, List<Vector2> starts) {
        var world = new World().addSystem(new AggroSystem()).addSystem(new ChaseSystem(new NavGrids(level))).addSystem(new HopSystem(level))
            .addSystem(new PhysicsSystem(level));
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(5, 7, Level.FLOOR_H))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        var orcs = new ArrayList<Vector3>();
        for (var at : starts) orcs.add(EnemySpawner.spawn(world, mob, at.x, at.y)
            .getComponent(TransformComponent.class).orElseThrow().pos);
        for (float t = 0; t < SECONDS; t += TICK) world.update(TICK);
        return orcs.stream().filter(orc -> orc.y > THROUGH).count();
    }

    @Test
    void twoOrcsDoNotHoldEachOtherOff() {
        assertEquals(2, through(List.of(new Vector2(3.5f, 0.5f), new Vector2(2, 3))));
        assertEquals(2, through(List.of(new Vector2(4, 2), new Vector2(6, 2))), "as near as each other");
    }

    /**
     * There is hardly more room than an orc takes, too little for it to trust a straight line.
     */
    @Test
    void oneGetsThroughBetweenTwoTrunksFromAnywhere() {
        var level = walled(Blocks.stack(Blocks.GRASS, Blocks.TRUNK, Blocks.LEAVES), 5, 6);
        // As far away as it notices the hero.
        for (float f = 2; f <= 8; f += 0.4f)
            for (float g = 1; g <= 3; g += 0.4f)
                assertEquals(1, through(level, Enemies.ORC, List.of(new Vector2(f, g))), "from " + f + ", " + g);
    }

    @Test
    void aBigOnePassesByTheGapItDoesNotFitForAWiderOne() {
        for (float f = 2; f <= 8; f += 1.5f) {
            var from = List.of(new Vector2(f, 1.5f));
            assertEquals(1, through(walled(Blocks.stack(Blocks.GRASS), 5, 8, 9), Enemies.ORC_WARLORD, from), "from " + f);
            assertEquals(0, through(LEVEL, Enemies.ORC_WARLORD, from), "from " + f);
        }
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
