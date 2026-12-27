package io.github.asdru22.fridium.combat.artefacts;

import io.github.asdru22.fridium.combat.ArtefactAction;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.EffectDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.stats.Strength;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives {@code effect} for {@code seconds} to its wearer and every living ally within {@code radius} tiles; with a
 * radius of 0, to its wearer alone. Allies that cannot have effects are passed over.
 */
public record GrantEffect(EffectDef effect, float seconds, float radius) implements ArtefactAction {
    public GrantEffect {
        if (seconds <= 0 || radius < 0) throw new IllegalArgumentException("bad seconds or radius");
    }

    @Override
    public void use(Use use) {
        if (radius == 0) {
            give(use.user());
            return;
        }
        use.user().getComponent(TransformComponent.class).ifPresent(t ->
            use.targets().eachAlly(use.user(), t.pos, radius, this::give));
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
        args.put("radius", (double) radius);
        return args;
    }
}
