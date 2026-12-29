package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.perks.MarkWireEnds;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.List;

/**
 * The next {@code shots} of whoever has the effect mark the ends of a wire ({@link TripwireComponent}). If the effect is
 * over before the last of them is shot, those already shot are for nothing.
 */
public record TieShots(int shots) implements EffectRule {
    @Override
    public void start(World world, Entity e) {
        e.getOrAdd(PerksComponent.class, () -> new PerksComponent(List.of())).add(TieShots.class, new MarkWireEnds());
        e.addComponent(TripwireComponent.class, new TripwireComponent(shots));
    }

    /**
     * Cast again: a new wire, which none of the last one's shots count for.
     */
    @Override
    public void renew(World world, Entity e) {
        start(world, e);
    }

    @Override
    public void end(World world, Entity e) {
        e.getComponent(PerksComponent.class).ifPresent(perks -> perks.remove(TieShots.class));
        // One whose shots were all made waits for them to stop.
        if (e.getComponent(TripwireComponent.class).filter(wire -> !wire.allShot()).isPresent())
            e.removeComponent(TripwireComponent.class);
    }
}
