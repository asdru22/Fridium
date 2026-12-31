package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.DashBlow;
import io.github.asdru22.fridium.combat.dashes.Passing;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Dashes toward the cursor, stopping on it or after {@link #RANGE} tiles, whichever is nearer. Every entity passed
 * through takes {@link #DAMAGE} flat damage, raised by the caster's {@link Stat#DASH_POWER} and scaled by its
 * {@link Stat#ABILITY_DAMAGE}, which never crits, and is pushed by the caster's {@link Stat#KNOCKBACK} along the dash.
 */
public final class DashAbility implements Ability {
    /**
     * Farthest the dash goes, in tiles.
     */
    public static final float RANGE = 4;
    /**
     * Tiles per second.
     */
    public static final float SPEED = 20;
    /**
     * Flat damage, before {@link Stat#DASH_POWER} and {@link Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 10;
    private static final double COST = 30;

    @Override
    public String id() {
        return "dash";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return cost(stats);
    }

    /**
     * Mana every version of Dash takes from a caster with {@code stats}.
     */
    static double cost(StatsComponent stats) {
        return Math.max(0, COST - stats.value(Stat.DASH_MANA_CUT));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", DashBlow.damage(stats, DAMAGE), "range", (double) RANGE);
    }

    @Override
    public void cast(World world, Entity caster, Vector3 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(target.x - t.pos.x, target.y - t.pos.y);
            float distance = Math.min(dir.len(), RANGE);
            if (distance < 1e-3f) return;
            dir.nor();
            caster.addComponent(DashComponent.class, new DashComponent(dir, SPEED, distance / SPEED,
                new Passing(DashBlow.of(caster, DAMAGE)), price(caster)));
            caster.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(dir));
        });
    }

    @Override
    public void forgotten(Entity self) {
        stop(self);
    }

    /**
     * Ends the dash {@code self} is in the middle of, if it is in one, where it is: it lands on nobody.
     */
    static void stop(Entity self) {
        if (!self.hasComponent(DashComponent.class)) return;
        self.removeComponent(DashComponent.class);
        self.getComponent(VelocityComponent.class).ifPresent(v -> v.v.set(0, 0, v.v.z));
    }
}
