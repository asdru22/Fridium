package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: forgets a {@link JudgementComponent}'s foe once it dies, leaves the world or its mark runs out. Add it
 * before {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, so a death is noticed on the tick it happens.
 */
public final class JudgementSystem implements GameSystem {
    private final List<Entity> over = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(JudgementComponent.class, (caster, judgement) -> {
            var foe = judgement.marked;
            if (!world.contains(foe) || !Combat.alive(foe) || !marked(foe)) over.add(caster);
        });
        for (var caster : over) caster.removeComponent(JudgementComponent.class);
        over.clear();
    }

    private static boolean marked(Entity foe) {
        return foe.getComponent(EffectsComponent.class)
            .map(fx -> fx.active().stream().anyMatch(a -> a.def == Effects.MARKED)).orElse(false);
    }
}
