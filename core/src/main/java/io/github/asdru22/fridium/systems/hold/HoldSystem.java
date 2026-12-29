package io.github.asdru22.fridium.systems.hold;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.hold.HoldComponent;
import io.github.asdru22.fridium.components.hold.HoldableComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.strings.Txt;

/**
 * Server side: a living hero uses a thing ({@link HoldableComponent}: a door, a grave) once its player has held the
 * button on it ({@link PlayerInputComponent#held}) for the thing's seconds, in its reach the whole time. Letting go,
 * walking out of reach or holding another thing starts the hold over; the thing's
 * {@link io.github.asdru22.fridium.components.hold.HoldRule} may restart or refuse it on any tick too. A finished hold
 * goes to the {@link Listener}, which must not spawn during the update. Add it after every system that hurts, before
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem}, which clears the hits taken
 * ({@link io.github.asdru22.fridium.entities.GraveRule}).
 */
public final class HoldSystem implements GameSystem {
    private final Listener listener;

    public HoldSystem(Listener listener) {
        this.listener = listener;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PlayerInputComponent.class, TransformComponent.class, (hero, in, at) -> {
            var hold = hero.getOrAdd(HoldComponent.class, HoldComponent::new);
            var held = in.held < 0 || hero.hasComponent(DyingComponent.class) ? null : inReach(world, in.held, at);
            if (held == null) {
                hold.release();
                return;
            }
            var holdable = held.getComponent(HoldableComponent.class).orElseThrow();
            if (hold.target != in.held) hold.start(in.held, holdable.seconds());
            switch (holdable.rule().step(world, hero, held)) {
                case COUNT -> hold.refused = false;
                case RESTART -> {
                    hold.refused = false;
                    hold.seconds = 0;
                    return;
                }
                case REFUSE -> {
                    if (!hold.refused) listener.refused(hero, holdable.rule().refusal(held));
                    hold.refused = true;
                    hold.seconds = 0;
                    return;
                }
            }
            hold.seconds += delta;
            if (hold.seconds < hold.needed) return;
            hold.release();
            listener.done(hero, held);
        });
    }

    /**
     * The holdable thing with network id {@code id} if its rule lets it be held and a hero at {@code from} reaches
     * it, else null.
     */
    private static Entity inReach(World world, int id, TransformComponent from) {
        var found = world.find(HoldableComponent.class, NetIdComponent.class, (e, h, netId) -> netId.id() == id);
        if (found.isEmpty()) return null;
        var held = found.get();
        var holdable = held.getComponent(HoldableComponent.class).orElseThrow();
        var at = held.getComponent(TransformComponent.class);
        if (at.isEmpty() || !holdable.rule().holdable(held) || !Reach.within(from.pos, at.get().pos, holdable.reach()))
            return null;
        return held;
    }

    /**
     * What finished and refused holds ask for.
     */
    public interface Listener {
        /**
         * {@code hero} held {@code held} long enough: what that does is up to what {@code held} is.
         */
        void done(Entity hero, Entity held);

        /**
         * {@code hero}'s hold is refused, and its player should be told {@code reason}.
         */
        void refused(Entity hero, Txt reason);
    }
}
