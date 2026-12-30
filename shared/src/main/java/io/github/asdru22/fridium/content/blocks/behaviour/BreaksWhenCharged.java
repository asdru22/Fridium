package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.ecs.Entity;

/**
 * A boss that charges into the block brings it down, with all that stands on it. Such a block standing on something is
 * a pillar ({@link io.github.asdru22.fridium.level.Pillars}).
 */
public record BreaksWhenCharged() implements Charged {
    @Override
    public boolean charged(BlockContext at, Entity by) {
        return at.breaks();
    }
}
