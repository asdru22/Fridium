package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.net.PlayerIds;

import java.util.function.IntPredicate;

/**
 * Server side: limits who is sent the entity. {@code SnapshotSystem} sends it only to clients whose connection id
 * {@code visibleTo} accepts, and {@code PickupSystem} lets only those clients' heroes take it. Without it an entity
 * is public: everyone sees it and any hero may take it.
 */
public record VisibilityComponent(IntPredicate visibleTo) implements Component {
    /**
     * Visible to the player with id {@code playerId} only, on whatever connection {@code ids} says it plays now, such
     * as loot rolled for it ({@link OwnerComponent}).
     */
    public static VisibilityComponent ownedBy(String playerId, PlayerIds ids) {
        return new VisibilityComponent(connection -> playerId.equals(ids.of(connection)));
    }
}
