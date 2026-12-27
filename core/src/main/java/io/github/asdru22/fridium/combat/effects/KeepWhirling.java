package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.combat.perks.Momentum;
import io.github.asdru22.fridium.combat.perks.WeaponHits;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.PerksComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Ends {@link Effects#WHIRLING} once its {@link Momentum} is worn no more, so no other weapon gets to use the speed.
 */
public final class KeepWhirling implements EffectRule {
    @Override
    public void tick(World world, Entity e, float delta) {
        if (e.getComponent(PerksComponent.class).filter(KeepWhirling::momentum).isPresent()) return;
        e.getComponent(EffectsComponent.class).ifPresent(effects -> e.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.end(stats, Effects.WHIRLING)));
    }

    private static boolean momentum(PerksComponent perks) {
        return perks.all().stream().anyMatch(perk -> perk instanceof WeaponHits(Momentum momentum));
    }
}
