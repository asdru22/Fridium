package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.ability.HookComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.Map;
import java.util.Optional;

/**
 * Grappling Hook: throws a hook on a rope to the cursor, {@link #RANGE} tiles far at most ({@link HookComponent}), and
 * pulls the caster to where it lands, past foes and without hurting them. The first wall or raised block in its way, too
 * high to walk up, catches it earlier, and the caster is pulled up against that. One that cannot move the caster at all
 * comes back and does nothing, but was cast all the same. Cannot be cast at a cursor nearer than {@link #NEAREST} tiles,
 * while the last one is out, or in the middle of a dash.
 */
public final class HookAbility implements Ability {
    /**
     * Farthest the hook flies, in tiles.
     */
    public static final float RANGE = 10;
    /**
     * Nearest cursor it is thrown at, in tiles.
     */
    public static final float NEAREST = 1;
    /**
     * Tiles per second the hook flies, out and back.
     */
    public static final float THROW_SPEED = 30;
    /**
     * Tiles per second it pulls at most.
     */
    public static final float PULL_SPEED = 18;
    private static final double COST = 20;
    private static final float COOLDOWN = 3;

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
    public Optional<Outcome> refuse(World world, Entity caster, Vector3 target) {
        if (caster.hasComponent(HookComponent.class) || caster.hasComponent(DashComponent.class))
            return Optional.of(Outcome.ON_COOLDOWN);
        boolean near = caster.getComponent(TransformComponent.class)
            .map(t -> target.dst(t.pos) < NEAREST || way(t.pos, target).isZero(1e-3f)).orElse(false);
        return near ? Optional.of(Outcome.TOO_CLOSE) : Optional.empty();
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var way = way(t.pos, target);
            float reach = Math.min(way.len(), RANGE);
            way.nor();
            caster.addComponent(HookComponent.class, new HookComponent(way, reach));
            caster.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(way));
        });
    }

    /**
     * From {@code from} to {@code target} along the floor, which is how the hook flies; zero for one straight above.
     */
    private static Vector2 way(Vector3 from, Vector3 target) {
        return new Vector2(target.x - from.x, target.y - from.y);
    }

    /**
     * Ends the pull too, which is a dash.
     */
    @Override
    public void forgotten(Entity self) {
        self.removeComponent(HookComponent.class);
        DashAbility.stop(self);
    }
}
