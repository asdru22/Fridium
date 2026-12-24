package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.TotemSpawner;

import java.util.Map;

/**
 * Plants a totem of {@code def} at the caster's feet, on the caster's team. Ignores the cursor: a totem guards where
 * its owner stands. A caster has one standing: planting again replaces it.
 *
 * @param id       unique, sent over the network
 * @param manaCost mana it takes
 * @param def      the totem it plants
 */
public record TotemAbility(String id, double manaCost, TotemDef def) implements Ability {
    /**
     * Its totem's numbers ({@link TotemDef#args}).
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return def.args(stats);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        TotemSpawner.plant(world, def, caster, id);
    }
}
