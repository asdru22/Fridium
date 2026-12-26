package io.github.asdru22.fridium.content.enemies;

import io.github.asdru22.fridium.components.combat.PillarBoundComponent;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * A mob with this ability has one effect while a pillar of its level stands, and another once none does.
 */
public record PillarBound(EffectDef standing, EffectDef fallen) implements MobAbility {
    @Override
    public void give(Entity mob) {
        mob.addComponent(PillarBoundComponent.class, new PillarBoundComponent(standing, fallen));
    }
}
