package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.hold.HoldableComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Server side: the grave a dead hero leaves where it fell ({@link io.github.asdru22.fridium.server.Grave}), standing
 * on the floor while the party is in its room. A living teammate holding the button on it brings the hero back
 * ({@link io.github.asdru22.fridium.systems.hold.HoldSystem}, {@link GraveRule}).
 */
public final class Tombstone {
    /**
     * Share of its max health a hero brought back at its grave has.
     */
    public static final double HEALTH = 0.1;
    /**
     * Share of its max health a dead hero has when the party reaches the next depth.
     */
    public static final double RESPAWN_HEALTH = 0.3;

    private Tombstone() {
    }

    /**
     * A grave at (f, g) of the hero of the player named {@code name}, which clients show on hover.
     */
    public static Entity spawn(World world, String name, float f, float g) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(TombstoneComponent.class, new TombstoneComponent())
            .addComponent(HoldableComponent.class, new HoldableComponent(Props.GRAVE, GraveRule.RULE))
            .addComponent(NetKindComponent.class, NetKindComponent.of(Props.GRAVE, name));
    }
}
