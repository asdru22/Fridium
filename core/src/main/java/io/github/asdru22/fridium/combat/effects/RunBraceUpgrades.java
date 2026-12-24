package io.github.asdru22.fridium.combat.effects;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.EffectRule;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.content.abilities.BraceUpgrade;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

/**
 * Runs the {@link BraceUpgrade}s of whoever has the effect while it is alive. For the effect of every version of Brace.
 */
public final class RunBraceUpgrades implements EffectRule {
    @Override
    public void tick(World world, Entity e, float delta) {
        if (!Combat.alive(e)) return;
        e.getComponent(AbilitiesComponent.class).ifPresent(abilities ->
            abilities.upgrades(BraceUpgrade.class).forEach(upgrade -> upgrade.tick(world, e, delta)));
    }

    @Override
    public void end(World world, Entity e) {
        if (!Combat.alive(e)) return;
        e.getComponent(AbilitiesComponent.class).ifPresent(abilities ->
            abilities.upgrades(BraceUpgrade.class).forEach(upgrade -> upgrade.ended(world, e)));
    }
}
