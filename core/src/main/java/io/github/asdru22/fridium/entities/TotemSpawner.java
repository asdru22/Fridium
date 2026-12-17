package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.ability.TotemComponent;
import io.github.asdru22.fridium.components.combat.TeamComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.GravityComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Server side: turns a {@link TotemDef} into a totem planted by {@code owner}, on the owner's team. It has no health,
 * so nothing can hit it or goes after it. It falls to the ground if planted in the air. Clients add its sprite and show
 * its radius as {@link TotemDef#area}: a circle on the floor or a dome.
 */
public final class TotemSpawner {
    private TotemSpawner() {
    }

    /**
     * Plants {@code def} at {@code owner}'s feet; nothing if the owner has no position. Call outside {@link World}
     * iteration.
     */
    public static void plant(World world, TotemDef def, Entity owner) {
        owner.getComponent(TransformComponent.class).ifPresent(t -> spawn(world, def, owner, t.pos.x, t.pos.y, t.pos.z));
    }

    /**
     * Plants {@code def} at {@code f}, {@code g}, {@code h}. Call outside {@link World} iteration.
     */
    public static Entity spawn(World world, TotemDef def, Entity owner, float f, float g, float h) {
        var totem = world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, h))
            .addComponent(VelocityComponent.class, new VelocityComponent())
            .addComponent(GravityComponent.class, new GravityComponent(Hero.GRAVITY))
            .addComponent(TotemComponent.class, new TotemComponent(def, owner))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.TOTEM, def.id()));
        def.area().mark(totem, def.radius());
        owner.getComponent(TeamComponent.class).ifPresent(team -> totem.addComponent(TeamComponent.class, team));
        return totem;
    }
}
