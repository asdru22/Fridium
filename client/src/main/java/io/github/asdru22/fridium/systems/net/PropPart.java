package io.github.asdru22.fridium.systems.net;

import io.github.asdru22.fridium.content.props.PropDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Client side: what one prop is drawn with that its {@link PropDef} does not say, as it is the only one that has it.
 * {@link PropVisuals} holds one per such prop.
 */
interface PropPart {
    /**
     * Adds to, or takes from, the new replica {@code e} of a {@code def} naming {@code names}, null for nothing, which has
     * all that {@code def} says already.
     */
    void add(Entity e, PropDef def, String names);
}
