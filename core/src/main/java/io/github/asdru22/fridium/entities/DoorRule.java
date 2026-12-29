package io.github.asdru22.fridium.entities;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.hold.HoldRule;
import io.github.asdru22.fridium.components.level.DoorComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.strings.Txt;

/**
 * A door: held only while it {@link DoorComponent#open opens} (it awaits nobody and is no entrance), and counting only
 * while no mob keeps it {@link DoorComponent#shut shut} and every living hero of the world is within
 * {@link Door#GATHER} of it, as the party goes through together. The hero holding is refused once each time either is
 * not so; a shut door says it is shut, wherever the party stands.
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
        return !shut(held) && gathered(world, held) ? Step.COUNT : Step.REFUSE;
    }

    @Override
    public Txt refusal(Entity held) {
        return shut(held) ? Txt.DOOR_SHUT : Txt.DOOR_GATHER;
    }

    private static boolean shut(Entity door) {
        return door.getComponent(DoorComponent.class).map(d -> d.shut).orElse(false);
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
