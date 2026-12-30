package io.github.asdru22.fridium.combat.perks;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Perk;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Held while a tripwire waits for its shots: each one its holder makes marks an end of it ({@link TripwireComponent}),
 * and the last ends the wait.
 *
 * @param effect what the holder has while it waits
 */
public record MarkWireEnds(EffectDef effect) implements Perk {
    @Override
    public void onShot(Entity self, ProjectileComponent shot) {
        self.getComponent(TripwireComponent.class).filter(wire -> !wire.allShot()).ifPresent(wire -> {
            int end = wire.shot++;
            shot.ends.add((world, at) -> wire.ends[end] = new Vector3(at));
            if (wire.allShot()) self.getComponent(StatsComponent.class).ifPresent(stats ->
                self.getComponent(EffectsComponent.class).ifPresent(fx -> fx.end(stats, effect)));
        });
    }
}
