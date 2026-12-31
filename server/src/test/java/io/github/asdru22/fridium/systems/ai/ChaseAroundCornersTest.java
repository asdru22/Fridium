package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Team;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.enemies.Enemies;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.systems.physics.HopSystem;
import io.github.asdru22.fridium.systems.physics.PhysicsSystem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

/**
 * An orc is 0.7 tiles wide, so it catches on corners a line from its middle passes: it must go around them wherever
 * it and the hero stand, partly on a half step too.
 */
class ChaseAroundCornersTest {
    private static final Level LEVEL = Level.parse(
        ".........",
        "...2.....",
        "..a......",
        "..ab2....",
        "..a1.....",
        ".....2...",
        "P........");
    private static final float TICK = 1 / 60f;
    private static final float SECONDS = 8;
    /**
     * Where an orc strikes from.
     */
    private static final float NEAR = 1.4f;

    @Test
    void anOrcReachesTheHeroFromAnywhere() {
        var grid = new NavGrids(LEVEL);
        var stuck = new ArrayList<String>();
        // Steps that land bodies on every side of the tiles' edges.
        for (float hf = 0; hf <= 8; hf += 1.3f)
            for (float hg = 0; hg <= 6; hg += 1.3f)
                for (float of = 0; of <= 8; of += 0.7f)
                    for (float og = 0; og <= 6; og += 0.7f)
                        if (fits(hf, hg) && fits(of, og) && !reaches(grid, of, og, hf, hg))
                            stuck.add("(" + of + ", " + og + ") to (" + hf + ", " + hg + ")");
        assertTrue(stuck.isEmpty(), stuck.size() + " stuck: " + stuck);
    }

    private static boolean fits(float f, float g) {
        return Collision.fits(LEVEL, Hitbox.ACTOR, f, g, Collision.ground(LEVEL, Hitbox.ACTOR, f, g, Float.POSITIVE_INFINITY), Collision.STEP_UP);
    }

    private static boolean reaches(NavGrids grid, float of, float og, float hf, float hg) {
        var world = new World().addSystem(new ChaseSystem(grid)).addSystem(new HopSystem(LEVEL))
            .addSystem(new PhysicsSystem(LEVEL));
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(hf, hg, Collision.ground(LEVEL, Hitbox.ACTOR, hf, hg, Float.POSITIVE_INFINITY)))
            .addComponent(HealthComponent.class, new HealthComponent(100))
            .addComponent(TeamComponent.class, new TeamComponent(Team.HEROES));
        Vector3 orc = EnemySpawner.spawn(world, Enemies.ORC, of, og).getComponent(TransformComponent.class).orElseThrow().pos;
        orc.z = Collision.ground(LEVEL, Hitbox.ACTOR, of, og, Float.POSITIVE_INFINITY);
        // Beyond this it does not notice the hero.
        if (Vector2.dst(of, og, hf, hg) > 7) return true;
        for (float t = 0; t < SECONDS; t += TICK) {
            if (Vector2.dst(orc.x, orc.y, hf, hg) <= NEAR) return true;
            world.update(TICK);
        }
        return false;
    }
}
