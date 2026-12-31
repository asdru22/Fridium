package io.github.asdru22.fridium.content.totems;

import io.github.asdru22.fridium.combat.TotemAction;
import io.github.asdru22.fridium.content.AreaShape;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.sprites.SpriteRef;

import java.util.Objects;

/**
 * Builds a {@link TotemDef}, started by {@link TotemDef#builder}. Every part must be set, but for
 * {@link #healthShare}.
 */
public final class TotemBuilder {
    /**
     * Share of its owner's max health a totem has unless its def says otherwise.
     */
    private static final double HEALTH_SHARE = 0.5;

    private final String id;
    private SpriteRef sprite;
    private float lifetime;
    private float period;
    private ReachShape reach;
    private double healthShare = HEALTH_SHARE;
    private AreaShape area;
    private TotemAction action;

    TotemBuilder(String id) {
        this.id = id;
    }

    public TotemBuilder sprite(SpriteRef sprite) {
        this.sprite = sprite;
        return this;
    }

    /**
     * Seconds it stands if nothing hits it.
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
     * Tiles it reaches around its middle, as far up and down as along the floor.
     */
    public TotemBuilder radius(float radius) {
        this.reach = new Sphere(radius);
        return this;
    }

    /**
     * Its health, as a share of its owner's max health when planted; {@link #HEALTH_SHARE} if never called.
     */
    public TotemBuilder healthShare(double healthShare) {
        this.healthShare = healthShare;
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
     * @throws NullPointerException     if the sprite, reach, area or action is missing
     * @throws IllegalArgumentException for a lifetime, period or health share that is not positive
     */
    public TotemDef build() {
        Objects.requireNonNull(sprite, id + ": no sprite");
        Objects.requireNonNull(reach, id + ": no radius");
        Objects.requireNonNull(area, id + ": no area");
        Objects.requireNonNull(action, id + ": no action");
        return new TotemDef(id, sprite, lifetime, period, reach, healthShare, area, action);
    }

    /**
     * The totem, registered in {@link Totems}: only call it for a constant there.
     */
    TotemDef register() {
        return Totems.REGISTRY.register(build());
    }
}
