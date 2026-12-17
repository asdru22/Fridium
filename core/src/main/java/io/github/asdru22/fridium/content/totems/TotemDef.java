package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.AreaShape;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.HashMap;
import java.util.Map;

/**
 * A kind of totem: something a hero plants that stands still, cannot be hurt, acts on its own every {@code period}
 * seconds and crumbles after {@code lifetime} seconds. Data only, built into an entity by
 * {@link io.github.asdru22.fridium.entities.TotemSpawner}.
 *
 * @param id       name the server sends so clients find this def again, unique among totems
 * @param name     what players call it
 * @param sprite   what clients draw it with
 * @param lifetime seconds it stands
 * @param period   seconds between two of its actions; the first comes one period after it is planted
 * @param radius   tiles it reaches, shown on the floor
 * @param area     how its reach is shown: a circle on the floor or a dome over it
 * @param action   what it does each period
 */
public record TotemDef(String id, String name, SpriteRef sprite, float lifetime, float period, float radius,
                       AreaShape area, TotemAction action) implements DescriptionArgs {
    public TotemDef {
        if (lifetime <= 0 || period <= 0 || radius <= 0)
            throw new IllegalArgumentException("Totem " + id + " needs a positive lifetime, period and radius");
    }

    /**
     * A totem that registers itself in {@link Totems}, so only call it for a constant there.
     */
    static TotemDef of(String id, String name, SpriteRef sprite, float lifetime, float period, float radius,
                       AreaShape area, TotemAction action) {
        return Totems.REGISTRY.register(new TotemDef(id, name, sprite, lifetime, period, radius, area, action));
    }

    /**
     * Its action's numbers, then {@code seconds} it stands, {@code radius} it reaches and {@code period} between
     * actions: for the description of whatever plants it.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(action.args(stats));
        args.put("seconds", (double) lifetime);
        args.put("radius", (double) radius);
        args.put("period", (double) period);
        return args;
    }
}
