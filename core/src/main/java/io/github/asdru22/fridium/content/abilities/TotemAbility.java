package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.TotemSpawner;
import io.github.asdru22.fridium.stats.Stat;

import java.util.HashMap;
import java.util.Map;

/**
 * Plants a totem of {@code def} at the caster's feet, on the caster's team. Ignores the cursor: a totem guards where
 * its owner stands. The caster's stats improve the totem ({@link TotemBoost}) and say how many it may have standing, one
 * without any: planting one more replaces the oldest.
 *
 * @param id       unique, sent over the network
 * @param baseCost mana it takes, before {@link Stat#TOTEM_MANA_CUT}
 * @param def      the totem it plants
 */
public record TotemAbility(String id, double baseCost, TotemDef def) implements Ability {
    @Override
    public double manaCost(StatsComponent stats) {
        return Math.max(0, baseCost - stats.value(Stat.TOTEM_MANA_CUT));
    }

    /**
     * Its totem's numbers ({@link TotemDef#args}), with the {@code seconds} it stands for a caster with {@code stats}.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(def.args(stats));
        args.put("seconds", (double) TotemBoost.of(stats).lifetime(def));
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        var boost = caster.getComponent(StatsComponent.class).map(TotemBoost::of).orElse(TotemBoost.NONE);
        TotemSpawner.plant(world, def, caster, id, boost);
    }
}
