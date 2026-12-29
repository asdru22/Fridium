package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.Map;
import java.util.Optional;

/**
 * Grappling Hook: throws a hook on a rope toward the cursor, {@link #RANGE} tiles far wherever the cursor is
 * ({@link HookComponent}). It holds on to the first wall or raised block in its way, too high to walk up, and pulls the
 * caster up against it, past foes and without hurting them. One that meets no block comes back and does nothing, but was
 * cast all the same. Cannot be cast while the last one is out, or in the middle of a dash.
 */
public final class HookAbility implements Ability {
    /**
     * Farthest the hook flies, in tiles.
     */
    public static final float RANGE = 6;
    /**
     * Tiles per second the hook flies, out and back.
     */
    public static final float THROW_SPEED = 30;
    /**
     * Tiles per second it pulls at most.
     */
    public static final float PULL_SPEED = 18;
    private static final double COST = 20;
    private static final float COOLDOWN = 6;

    @Override
    public String id() {
        return "grappling_hook";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return COST;
    }

    @Override
    public float cooldown() {
        return COOLDOWN;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("range", (double) RANGE);
    }

    /**
     * Refused in the middle of a dash: the pull would replace it, and it would then never land.
     */
    @Override
    public Optional<Outcome> refuse(World world, Entity caster, Vector2 target) {
        return caster.hasComponent(HookComponent.class) || caster.hasComponent(DashComponent.class)
            ? Optional.of(Outcome.ON_COOLDOWN) : Optional.empty();
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var way = new Vector2(target).sub(t.pos.x, t.pos.y);
            // At its own feet, it throws where it aimed last.
            if (way.isZero(1e-3f))
                way.set(caster.getComponent(AimComponent.class).map(aim -> aim.dir).orElse(Vector2.X));
            way.nor();
            caster.addComponent(HookComponent.class, new HookComponent(way));
            caster.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(way));
        });
    }
}
