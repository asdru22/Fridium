package io.github.asdru22.fridium.content.blocks.behaviour;

import io.github.asdru22.fridium.components.combat.SpikedComponent;
import io.github.asdru22.fridium.content.blocks.BlockLook;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Network;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.List;

/**
 * Spikes that come out of the floor for a second, then hide for two, all of a level in step. They hurt whoever stands on
 * them while they are out, hero or mob, once each time they come out, however many of their tiles it crosses.
 * <p>
 * Both how they look and when they hurt follow from the tick alone. As players see the level a little late, spikes just
 * out still look hidden to them: they hurt only from {@link Network#DRAWN_LATE} on.
 *
 * @param out    drawn while they are out
 * @param hidden drawn while they are not
 * @param share  of its full health somebody loses, from 0 to 1
 */
public record Spikes(SpriteRef out, SpriteRef hidden, double share) implements StoodOn, BlockLook {
    /**
     * Ticks they are hidden, which come first, and out.
     */
    private static final int HIDDEN = 2 * Network.TICK_RATE, OUT = Network.TICK_RATE;
    /**
     * Ticks they are out before they hurt.
     */
    private static final int HARMLESS = Math.round(Network.DRAWN_LATE * Network.TICK_RATE);

    @Override
    public List<SpriteRef> pictures() {
        return List.of(out, hidden);
    }

    @Override
    public int shown(int tick) {
        return since(tick) >= 0 ? 0 : 1;
    }

    @Override
    public void stoodOn(BlockContext at, Entity who) {
        if (since(at.tick()) < HARMLESS) return;
        int time = Math.floorDiv(at.tick(), HIDDEN + OUT);
        var spiked = who.getOrAdd(SpikedComponent.class, SpikedComponent::new);
        if (spiked.time != time && at.hurts(who, share)) spiked.time = time;
    }

    /**
     * Ticks since they came out; negative while they are hidden.
     */
    private static int since(int tick) {
        return Math.floorMod(tick, HIDDEN + OUT) - HIDDEN;
    }
}
