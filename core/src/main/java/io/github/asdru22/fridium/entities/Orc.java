package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ai.ChaseAIComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.EnemyAttackComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.LevelComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

/**
 * A server-side enemy that chases the nearest player and strikes in melee. Clients add its sprite and health bar.
 */
public final class Orc {
    /**
     * Highest step an orc gets up, in blocks: a full block, by hopping, where heroes must jump.
     */
    public static final float STEP_UP = 1;
    /**
     * Same fall as a hero's, in tiles per second squared.
     */
    private static final float GRAVITY = Hero.GRAVITY;
    /**
     * Hop speed in tiles per second: peaks about 1.35 blocks up under {@link #GRAVITY}, clearing a full block.
     */
    private static final float HOP_SPEED = 9;

    private Orc() {
    }

    public static Entity spawn(World world, float f, float g) {
        var stats = new StatsComponent().with(Stat.MAX_HEALTH, 100).with(Stat.DAMAGE, 8);
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(HopComponent.class, new HopComponent(HOP_SPEED, STEP_UP))
            // Slower than the player, so they can be outrun; they notice the player at 5 tiles and give up past 8.
            .addComponent(ChaseAIComponent.class, new ChaseAIComponent(2.5f, 7, 9, 0.8f))
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_LEFT))
            .addComponent(StatsComponent.class, stats)
            .addComponent(AttackerComponent.class, new AttackerComponent(Hit.Kind.MELEE))
            // Strikes within 1.4 tiles after a 0.3 s wind-up, at most every 1.2 s.
            .addComponent(EnemyAttackComponent.class, new EnemyAttackComponent(1.4f, 0.3f, 1.2f, 0.3f))
            .addComponent(HealthComponent.class, new HealthComponent(stats.value(Stat.MAX_HEALTH)))
            .addComponent(LevelComponent.class, new LevelComponent(1))
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ACTOR, "orc"));
    }
}
