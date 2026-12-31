package io.github.asdru22.fridium.combat.spawn;

import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.sprites.SpriteRef;
import io.github.asdru22.fridium.stats.Stat;

/**
 * Server side: the body every non-hero fighter shares (enemies and pets): it stands, falls, faces, has stats, effects
 * and health, animates and is drawn by clients as a {@link NetKind#ACTOR} from the {@code characters/} strip
 * {@code look}. How it moves and fights (chase, hop, strike, follow) is up to the caller, so an enemy without a strike
 * and a pet stay the same creature underneath.
 */
public final class Creature {
    private Creature() {
    }

    /**
     * Spawns the body at {@code f}, {@code g}, {@code h}, full health by {@code stats} as {@code effects} left them.
     * Call outside {@link World} iteration.
     */
    public static Entity spawn(World world, SpriteRef look, StatsComponent stats, EffectsComponent effects,
                               FacingComponent.Direction facing, float f, float g, float h) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(HitboxComponent.class, new HitboxComponent(Hitbox.ACTOR))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            // Same fall as a hero's.
            .addComponent(GravityComponent.class, new GravityComponent(GravityComponent.ACTOR))
            .addComponent(FacingComponent.class, new FacingComponent(facing))
            .addComponent(StatsComponent.class, stats)
            .addComponent(EffectsComponent.class, effects)
            .addComponent(HealthComponent.class, new HealthComponent(stats.value(Stat.MAX_HEALTH)))
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.ACTOR, look.name()));
    }
}
