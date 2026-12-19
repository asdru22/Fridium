package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.content.AreaShape;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Objects;

/**
 * Builds a {@link TotemDef}, started by {@link TotemDef#builder}. Every part must be set.
 */
public final class TotemBuilder {
    private final String id;
    private String name;
    private SpriteRef sprite;
    private float lifetime;
    private float period;
    private float radius;
    private AreaShape area;
    private TotemAction action;

    TotemBuilder(String id) {
        this.id = id;
    }

    public TotemBuilder name(String name) {
        this.name = name;
        return this;
    }

    public TotemBuilder sprite(SpriteRef sprite) {
        this.sprite = sprite;
        return this;
    }

    /**
     * Seconds it stands.
     */
    public TotemBuilder lifetime(float lifetime) {
        this.lifetime = lifetime;
        return this;
    }

    /**
     * Seconds between two of its actions.
     */
    public TotemBuilder period(float period) {
        this.period = period;
        return this;
    }

    /**
     * Tiles it reaches.
     */
    public TotemBuilder radius(float radius) {
        this.radius = radius;
        return this;
    }

    public TotemBuilder area(AreaShape area) {
        this.area = area;
        return this;
    }

    public TotemBuilder action(TotemAction action) {
        this.action = action;
        return this;
    }

    /**
     * The totem, without registering it: for one-off totems in tests.
     *
     * @throws NullPointerException     if the name, sprite, area or action is missing
     * @throws IllegalArgumentException for a lifetime, period or radius that is not positive
     */
    public TotemDef build() {
        Objects.requireNonNull(name, id + ": no name");
        Objects.requireNonNull(sprite, id + ": no sprite");
        Objects.requireNonNull(area, id + ": no area");
        Objects.requireNonNull(action, id + ": no action");
        return new TotemDef(id, name, sprite, lifetime, period, radius, area, action);
    }

    /**
     * The totem, registered in {@link Totems}: only call it for a constant there.
     */
    TotemDef register() {
        return Totems.REGISTRY.register(build());
    }
}
