package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;

/**
 * Server side: spawns a circle on the floor that shows for a moment where an area effect reached, then goes away.
 */
public final class AreaFlash {
    private AreaFlash() {
    }

    /**
     * A circle {@code radius} tiles wide centred on ({@code f}, {@code g}), shown for {@code seconds}. Spawns an
     * entity, so call it outside {@link World} iteration.
     */
    public static Entity spawn(World world, float f, float g, float radius, float seconds) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(AreaFlashComponent.class, new AreaFlashComponent(radius, seconds))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.AREA, null));
    }
}
