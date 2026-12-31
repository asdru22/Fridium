package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.KegBlast;
import io.github.asdru22.fridium.combat.Launch;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.KegUpgrade;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape;

import java.util.Map;

/**
 * Each blast throws {@code arrows} arrows of {@code damage} each, evenly in all directions. They set off no other keg.
 */
public record NailBomb(int arrows, double damage) implements KegUpgrade {
    /**
     * Tiles per second along the floor, and tiles they fly over flat ground.
     */
    private static final float SPEED = 14, RANGE = 5;

    @Override
    public void blown(World world, KegBlast blast, ReachShape reach) {
        var owner = blast.keg().owner;
        var hit = Combat.abilityHit(owner, damage);
        // Up just enough to reach the floor at the end of the range.
        float flight = (RANGE - Launch.AHEAD) / SPEED;
        float lift = Projectiles.ARROW.gravity() * flight / 2 - Launch.HEIGHT / flight;
        for (int i = 0; i < arrows; i++) {
            float angle = MathUtils.PI2 * i / arrows;
            var dir = new Vector2(MathUtils.cos(angle), MathUtils.sin(angle));
            ProjectileSpawner.spawn(world, Projectiles.ARROW, owner, Launch.start(blast.at(), dir),
                    new Vector3(dir.x * SPEED, dir.y * SPEED, lift), dir, 0, hit)
                .getComponent(ProjectileComponent.class).ifPresent(arrow -> {
                    // Frames of their own, so they shield no foe from the hero's shots.
                    arrow.source = blast.self();
                    arrow.foesOnly = true;
                });
        }
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("arrows", (double) arrows, "damage", stats.abilityDamage(damage));
    }
}
