package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.sprites.SpriteRef;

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
 * @param radius   tiles it reaches, drawn as a circle on the floor
 * @param area     how that circle looks
 * @param action   what it does each period
 */
public record TotemDef(String id, String name, SpriteRef sprite, float lifetime, float period, float radius,
                       AreaLook area, TotemAction action) {
    public TotemDef {
        if (lifetime <= 0 || period <= 0 || radius <= 0)
            throw new IllegalArgumentException("Totem " + id + " needs a positive lifetime, period and radius");
    }

    /**
     * A totem that registers itself in {@link Totems}, so only call it for a constant there.
     */
    static TotemDef of(String id, String name, SpriteRef sprite, float lifetime, float period, float radius,
                       AreaLook area, TotemAction action) {
        return Totems.REGISTRY.register(new TotemDef(id, name, sprite, lifetime, period, radius, area, action));
    }
}
