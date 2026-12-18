package io.github.asdru22.fridium.systems.hold;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Door;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.text.Txt;

/**
 * A door: held only while it {@link DoorComponent#open opens} (it awaits nobody and is no entrance), and counting only
 * while every living hero of the world is within {@link Door#GATHER} of it, as the party goes through together. The
 * hero holding is refused once each time the party is not all there.
 */
public final class DoorRule implements HoldRule {
    public static final DoorRule RULE = new DoorRule();

    private DoorRule() {
    }

    @Override
    public boolean holdable(Entity held) {
        return held.getComponent(DoorComponent.class).map(DoorComponent::open).orElse(false);
    }

    @Override
    public Step step(World world, Entity hero, Entity held) {
        return gathered(world, held) ? Step.COUNT : Step.REFUSE;
    }

    @Override
    public Txt refusal() {
        return Txt.DOOR_GATHER;
    }

    /**
     * Whether every living hero of {@code world} is within {@link Door#GATHER} of {@code door}.
     */
    private static boolean gathered(World world, Entity door) {
        var at = door.getComponent(TransformComponent.class).orElseThrow().pos;
        return world.find(PlayerInputComponent.class, TransformComponent.class,
            (hero, in, t) -> !hero.hasComponent(DyingComponent.class) && !Reach.within(t.pos, at, Door.GATHER)).isEmpty();
    }
}
