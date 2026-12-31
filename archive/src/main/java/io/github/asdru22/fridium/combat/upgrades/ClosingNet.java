package io.github.asdru22.fridium.combat.upgrades;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.HitboxComponent;
import io.github.asdru22.fridium.components.physics.ImmovableComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Hitbox;

import java.util.Map;

/**
 * An Electric Field shrinks evenly, down to {@code smallest} of its size (0.4 for 40%) as its time is up, and drags the
 * foes in it toward its middle at {@code pull} tiles per second: slower than they walk, so they get out, but late. What
 * nothing pushes, such as a boss, is {@link Effects#HINDERED} instead.
 */
public record ClosingNet(float smallest, float pull) implements WireUpgrade {
    /**
     * Seconds a foe stays hindered after it leaves: more than a tick, so the effect never ends and starts anew inside.
     */
    private static final float LINGER = 0.2f;

    public ClosingNet {
        if (!(smallest > 0 && smallest < 1)) throw new IllegalArgumentException("smallest must be between 0 and 1");
    }

    @Override
    public void tick(World world, Level level, WireComponent wire, float delta) {
        if (!wire.closed) return;
        // Of what is left to go, as much as of the time left: a field made to stay longer closes slower from then on.
        wire.closedIn += (1 - wire.closedIn) * Math.min(1, delta / wire.left);
        wire.resize(1 - (1 - smallest) * wire.closedIn);
        for (var foe : wire.caught) {
            if (foe.hasComponent(ImmovableComponent.class)) hinder(foe);
            else foe.getComponent(TransformComponent.class).ifPresent(t ->
                drag(level, HitboxComponent.of(foe), t.pos, wire.middle, delta));
        }
    }

    private void drag(Level level, Hitbox body, Vector3 pos, Vector3 middle, float delta) {
        var way = new Vector2(middle.x - pos.x, middle.y - pos.y).limit(pull * delta);
        Collision.slide(level, body, pos, way.x, way.y);
    }

    private static void hinder(Entity foe) {
        foe.getComponent(EffectsComponent.class).ifPresent(fx -> foe.getComponent(StatsComponent.class)
            .ifPresent(stats -> {
                // Never cuts one of a Light Beam short.
                if (fx.left(Effects.HINDERED) < LINGER) fx.apply(stats, Effects.HINDERED, LINGER);
            }));
    }

    /**
     * Its smallest {@code size}, in percent.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("size", (double) Math.round(100 * smallest));
    }
}
