package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;

import java.util.function.IntPredicate;

/**
 * Server side: limits who is sent the entity. {@code SnapshotSystem} sends it only to clients whose connection id
 * {@code visibleTo} accepts, and {@code PickupSystem} lets only those clients' heroes take it. Without it an entity
 * is public: everyone sees it and any hero may take it.
 */
public record VisibilityComponent(IntPredicate visibleTo) implements Component {
    /**
     * Visible to one client only, such as loot rolled for them.
     */
    public static VisibilityComponent only(int connectionId) {
        return new VisibilityComponent(id -> id == connectionId);
    }
}
