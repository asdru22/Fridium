package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.DashComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.FacingComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Dashes toward the cursor, stopping on it or after {@link #RANGE} tiles, whichever is nearer. Every entity passed
 * through takes {@link #DAMAGE} flat damage, scaled by the caster's {@link Stat#ABILITY_DAMAGE}, which never crits, and
 * is pushed by the caster's {@link Stat#KNOCKBACK} along the dash.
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
     * Flat damage, before {@link Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 10;
    private static final double COST = 30;

    @Override
    public String id() {
        return "dash";
    }

    @Override
    public String name() {
        return "Dash";
    }

    @Override
    public double manaCost() {
        return COST;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(DAMAGE), "range", (double) RANGE);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var dir = new Vector2(target).sub(t.pos.x, t.pos.y);
            float distance = Math.min(dir.len(), RANGE);
            if (distance < 1e-3f) return;
            dir.nor();
            float knockback = Combat.stat(caster, Stat.KNOCKBACK);
            caster.addComponent(DashComponent.class,
                new DashComponent(dir, SPEED, distance / SPEED, Combat.abilityHit(caster, DAMAGE), knockback));
            caster.getComponent(FacingComponent.class).ifPresent(f -> f.faceWorld(dir));
        });
    }
}
