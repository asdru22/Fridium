package io.github.asdru22.fridium.systems.ability;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.content.abilities.JudgementUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: forgets a {@link JudgementComponent}'s foe once it dies, leaves the world or its mark runs out, and tells
 * the caster's {@link JudgementUpgrade}s of one that died marked. Add it before {@link io.github.asdru22.fridium.systems.combat.DeathSystem}, so a death is noticed on the tick it happens.
 */
public final class JudgementSystem implements GameSystem {
    private final List<Over> over = new ArrayList<>();

    @Override
    public void update(World world, float delta) {
        world.eachEntity(JudgementComponent.class, (caster, judgement) -> {
            var foe = judgement.marked;
            if (!world.contains(foe) || !Combat.alive(foe) || !marked(foe)) over.add(new Over(caster, foe,
                world.contains(foe) && !Combat.alive(foe) && marked(foe)));
        });
        for (var o : over) o.caster.removeComponent(JudgementComponent.class);
        for (var o : over)
            if (o.died) o.caster.getComponent(AbilitiesComponent.class).ifPresent(abilities ->
                abilities.upgrades(JudgementUpgrade.class).forEach(upgrade -> upgrade.markedDied(world, o.caster, o.foe)));
        over.clear();
    }

    private static boolean marked(Entity foe) {
        return foe.getComponent(EffectsComponent.class)
            .map(fx -> fx.active().stream().anyMatch(a -> a.def == Effects.MARKED)).orElse(false);
    }

    /**
     * A mark that is over.
     *
     * @param died whether its foe died with it still on
     */
    private record Over(Entity caster, Entity foe, boolean died) {
    }
}
