package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.hold.HoldableComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent.Direction;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.props.DoorLook;
import io.github.asdru22.fridium.content.props.Props;
import io.github.asdru22.fridium.content.route.RoomId;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;

/**
 * Server side: a door standing on the floor, which a hero next to it holds open to go to another level
 * ({@link io.github.asdru22.fridium.systems.hold.HoldSystem}, {@link DoorRule}).
 */
public final class Door {
    /**
     * How close every living hero of the party must be for a door to open: the party goes through together.
     */
    public static final Reach.Range GATHER = new Reach.Range(3f, 2f);

    private Door() {
    }

    /**
     * A door at (f, g) leading to room {@code to}, looking {@code facing} (in the unturned view), drawn as
     * {@code look}. A door that is {@code opens} false never opens.
     */
    public static Entity spawn(World world, RoomId to, DoorLook look, boolean opens, float f, float g,
                               Direction facing) {
        return world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(f, g, Level.FLOOR_H))
            .addComponent(FacingComponent.class, new FacingComponent(facing))
            .addComponent(DoorComponent.class, new DoorComponent(to, look, opens))
            .addComponent(HoldableComponent.class, new HoldableComponent(Props.DOOR, DoorRule.RULE))
            .addComponent(NetKindComponent.class, NetKindComponent.of(Props.DOOR, look.name()));
    }
}
