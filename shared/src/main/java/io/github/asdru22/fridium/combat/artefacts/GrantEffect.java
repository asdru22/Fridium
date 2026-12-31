package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives {@code effect} for {@code seconds} to its wearer and every living ally within {@code reach}; without
 * one, null, to its wearer alone. Allies that cannot have effects are passed over.
 */
public record GrantEffect(EffectDef effect, float seconds, ReachShape reach) implements ArtefactAction {
    public GrantEffect {
        if (seconds <= 0) throw new IllegalArgumentException("seconds must be positive");
    }

    @Override
    public void use(Use use) {
        if (reach == null) {
            give(use.user());
            return;
        }
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            use.targets().eachAlly(use.user(), HitboxComponent.middle(use.user(), t.pos), reach, this::give));
    }

    private void give(Entity to) {
        to.getComponent(EffectsComponent.class).ifPresent(effects ->
            to.getComponent(StatsComponent.class).ifPresent(stats -> effects.apply(stats, effect, seconds)));
    }

    /**
     * The effect's stat changes by stat name after {@code given_}, apart from what the artefact gives while worn, then {@code seconds} and {@code radius}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats, Strength strength) {
        var args = new HashMap<String, Double>();
        DescriptionArgs.of(effect.stats()).args(stats).forEach((stat, value) -> args.put("given_" + stat, value));
        args.put("seconds", (double) seconds);
        args.put("radius", reach == null ? 0.0 : reach.width());
        return args;
    }
}
