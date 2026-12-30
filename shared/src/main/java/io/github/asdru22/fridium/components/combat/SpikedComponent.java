package io.github.asdru22.fridium.components.combat;

import io.github.asdru22.fridium.ecs.Component;

/**
 * Server side: when {@link io.github.asdru22.fridium.content.blocks.behaviour.Spikes} last hurt someone, so they do so
 * once each time they come out.
 */
public final class SpikedComponent implements Component {
    /**
     * How many times they had come out before, since the match began; -1 if they never hurt it.
     */
    public int time = -1;
}
