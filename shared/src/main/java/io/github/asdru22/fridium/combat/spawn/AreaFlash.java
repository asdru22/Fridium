package io.github.asdru22.fridium.combat.spawn;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.AreaFlashComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: spawns a circle on the floor that shows for a moment where an area effect reached, then goes away.
 */
public final class AreaFlash {
    private AreaFlash() {
    }

    /**
     * A circle of {@code radius} tiles on the ground under {@code at}, drawn as {@code look}, shown for
     * {@code seconds}. Spawns an entity, so call it outside {@link World} iteration.
     */
    public static Entity spawn(World world, Vector3 at, float radius, AreaLook look, float seconds) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, at.z))
            .addComponent(AreaFlashComponent.class, new AreaFlashComponent(seconds))
            .addComponent(AreaComponent.class, new AreaComponent(radius, look))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.AREA, null));
    }
}
