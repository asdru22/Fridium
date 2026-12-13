package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.ability.ManaComponent;
import io.github.asdru22.fridium.components.animation.AnimatorComponent;
import io.github.asdru22.fridium.components.combat.AttackerComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.control.WasdMovementComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.*;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

/**
 * The server-side components every player character shares: movement, jumping, health, mana and aim, all driven by
 * the {@link PlayerInputComponent} its client fills. Clients add the sprite, shadow and camera themselves, from
 * {@code look}, the name of its character sprite.
 */
public final class Hero {
    /**
     * Walking speed in tiles per second. Clients predict their own hero with these three, so keep them shared.
     */
    public static final float SPEED = 4;
    /**
     * Upward speed of a jump, in tiles per second.
     */
    public static final float JUMP_SPEED = 9;
    /**
     * Downward acceleration, in tiles per second squared.
     */
    public static final float GRAVITY = 30;

    private Hero() {
    }

    static Entity spawn(World world, String look, StatsComponent stats, AttackerComponent attackerComponent, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(GRAVITY))
            .addComponent(WasdMovementComponent.class, new WasdMovementComponent(SPEED))
            .addComponent(JumpComponent.class, new JumpComponent(JUMP_SPEED))
            .addComponent(PlayerComponent.class, new PlayerComponent())
            .addComponent(FacingComponent.class, new FacingComponent(FacingComponent.Direction.DOWN_RIGHT))
            .addComponent(StatsComponent.class, stats)
            .addComponent(HealthComponent.class, new HealthComponent(stats.value(Stat.MAX_HEALTH)))
            .addComponent(ManaComponent.class, new ManaComponent(stats.value(Stat.MAX_MANA)))
            .addComponent(AttackerComponent.class, attackerComponent)
            .addComponent(AimComponent.class, new AimComponent())
            .addComponent(PlayerInputComponent.class, new PlayerInputComponent())
            .addComponent(AnimatorComponent.class, new AnimatorComponent())
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.HERO, look));
    }
}
