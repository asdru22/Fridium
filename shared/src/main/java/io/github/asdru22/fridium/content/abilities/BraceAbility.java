package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.AbilitiesComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;

import java.util.Map;

/**
 * A version of the paladin's Brace: casts {@code brace} on its caster, then tells the caster's {@link BraceUpgrade}s. Its
 * effect must run their other hooks ({@link io.github.asdru22.fridium.combat.effects.RunBraceUpgrades}).
 */
public record BraceAbility(EffectAbility brace) implements Ability {
    @Override
    public String id() {
        return brace.id();
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return brace.manaCost(stats);
    }

    @Override
    public float cooldown() {
        return brace.cooldown();
    }

    /**
     * Seconds it lasts when cast with {@code stats}, before anything makes it longer.
     */
    public float seconds(StatsComponent stats) {
        return brace.seconds(stats);
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return brace.args(stats);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        brace.cast(world, caster, target);
        caster.getComponent(AbilitiesComponent.class).ifPresent(abilities ->
            abilities.upgrades(BraceUpgrade.class).forEach(upgrade -> upgrade.cast(world, caster)));
    }

    @Override
    public void forgotten(Entity self) {
        brace.forgotten(self);
    }
}
