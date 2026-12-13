package io.github.asdru22.fridium.components.net;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: the id that names the entity in snapshots and events. {@link io.github.asdru22.fridium.systems.net.SnapshotSystem}
 * gives one to every entity with a {@link NetKindComponent}.
 */
public record NetIdComponent(int id) implements Component {
}
