package io.github.asdru22.fridium.systems.level;

import io.github.asdru22.fridium.components.combat.DyingComponent;
import io.github.asdru22.fridium.components.combat.HitsTakenComponent;
import io.github.asdru22.fridium.components.level.ReviveComponent;
import io.github.asdru22.fridium.components.level.TombstoneComponent;
import io.github.asdru22.fridium.components.net.NetIdComponent;
import io.github.asdru22.fridium.components.net.PlayerInputComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.Tombstone;
import io.github.asdru22.fridium.physics.Reach;

import java.util.function.Consumer;

/**
 * Server side: a living hero brings back the hero of a grave once its player has held the button on it
 * ({@link PlayerInputComponent#held}) for {@link Tombstone#REVIVE} seconds, in reach the whole time. Letting go,
 * walking out of reach or holding another grave starts the hold over; so does any damage the reviver takes, though
 * the hold goes on counting from 0 while the button stays down. The grave reached is handed to the listener, which
 * brings its hero back; the listener must not spawn during the update. Add it after every system that hurts, before
 * {@link io.github.asdru22.fridium.systems.net.SnapshotSystem}, which clears the hits taken.
 */
public final class ReviveSystem implements GameSystem {
    private final Consumer<Entity> revived;

    public ReviveSystem(Consumer<Entity> revived) {
        this.revived = revived;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(PlayerInputComponent.class, TransformComponent.class, (hero, in, at) -> {
            var hold = hero.getOrAdd(ReviveComponent.class, ReviveComponent::new);
            var grave = in.held < 0 || hero.hasComponent(DyingComponent.class) ? null : graveInReach(world, in.held, at);
            if (grave == null) {
                hold.release();
                return;
            }
            if (hold.grave != in.held) hold.start(in.held);
            if (hurt(hero)) {
                hold.seconds = 0;
                return;
            }
            hold.seconds += delta;
            if (hold.seconds < Tombstone.REVIVE) return;
            hold.release();
            revived.accept(grave);
        });
    }

    /**
     * Whether {@code hero} took damage this tick; a dodged hit deals none.
     */
    private static boolean hurt(Entity hero) {
        return hero.getComponent(HitsTakenComponent.class)
            .map(taken -> {
                for (var hit : taken.hits) if (!hit.dodged() && hit.amount() > 0) return true;
                return false;
            })
            .orElse(false);
    }

    /**
     * The grave with network id {@code id} if a hero at {@code from} reaches it, else null.
     */
    private static Entity graveInReach(World world, int id, TransformComponent from) {
        var found = world.find(TombstoneComponent.class, NetIdComponent.class, (e, t, netId) -> netId.id() == id);
        if (found.isEmpty()) return null;
        var at = found.get().getComponent(TransformComponent.class);
        if (at.isEmpty() || !Reach.within(from.pos, at.get().pos, Tombstone.REACH)) return null;
        return found.get();
    }
}
