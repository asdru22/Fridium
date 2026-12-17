package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.TotemSpawner;
import io.github.asdru22.fridium.components.physics.TransformComponent;

import java.util.HashMap;
import java.util.Map;

/**
 * Plants a totem of {@code def} at the caster's feet, on the caster's team. Ignores the cursor: a totem guards where
 * its owner stands.
 *
 * @param id       unique, sent over the network
 * @param name     shown when cast
 * @param manaCost mana it takes
 * @param def      the totem it plants
 */
public record TotemAbility(String id, String name, double manaCost, TotemDef def) implements Ability {
    /**
     * Its totem's numbers, then {@code seconds} it stands, {@code radius} it reaches and {@code period} between
     * actions.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(def.action().args(stats));
        args.put("seconds", (double) def.lifetime());
        args.put("radius", (double) def.radius());
        args.put("period", (double) def.period());
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t ->
            TotemSpawner.spawn(world, def, caster, t.pos.x, t.pos.y, t.pos.z));
    }
}
