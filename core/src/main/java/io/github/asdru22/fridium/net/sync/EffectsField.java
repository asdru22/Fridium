package io.github.asdru22.fridium.net.sync;

import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.render.EffectIconsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.net.Protocol;

/**
 * The effects an entity has, how far each is through its time and how long it lasts, for effect icons and the
 * character window's effects column.
 */
final class EffectsField implements StateField {
    @Override
    public void write(Entity e, Protocol.EntityState s) {
        e.getComponent(EffectsComponent.class).map(EffectsComponent::active).filter(a -> !a.isEmpty()).ifPresent(active -> {
            s.effects = active.stream().map(a -> a.def.id()).toArray(String[]::new);
            s.effectProgress = new float[active.size()];
            s.effectDuration = new float[active.size()];
            for (int i = 0; i < s.effectProgress.length; i++) {
                s.effectProgress[i] = active.get(i).progress();
                s.effectDuration[i] = active.get(i).duration();
            }
        });
    }

    @Override
    public void read(Entity e, Protocol.EntityState a, Protocol.EntityState b, float alpha) {
        e.getComponent(EffectIconsComponent.class).ifPresent(icons -> icons.sync(b.effects, b.effectProgress, b.effectDuration));
    }
}
