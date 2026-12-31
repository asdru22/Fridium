package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Rains {@link #ARROWS} arrows from the sky onto random spots within {@link #RADIUS} tiles of the cursor (at most {@link #RANGE} tiles from the caster), marked by a
 * red circle on the floor until the last one lands. Each arrow deals {@link #DAMAGE} flat damage, scaled by the caster's
 * {@link Stat#ARROW_RAIN_POWER} and {@link Stat#ABILITY_DAMAGE}, and never crits.
 */
public final class ArrowRainAbility implements Ability {
    public static final int ARROWS = 15;
    /**
     * Radius of the area, in tiles.
     */
    public static final float RADIUS = 1.5f;
    /**
     * Farthest the area's center can be from the caster, in tiles.
     */
    public static final float RANGE = 15;
    /**
     * Flat damage of each arrow, before {@link Stat#ARROW_RAIN_POWER} and {@link Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 10;
    /**
     * Seconds between arrows.
     */
    private static final float INTERVAL = 0.06f;
    static final double COST = 25;

    @Override
    public String id() {
        return "arrow_rain";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return COST;
    }

    /**
     * Arrows one cast drops for a caster with {@code stats}: {@link #ARROWS} plus its {@link Stat#ARROW_RAIN_ARROWS}.
     */
    public static int arrows(StatsComponent stats) {
        return ARROWS + (int) Math.round(stats.value(Stat.ARROW_RAIN_ARROWS));
    }

    /**
     * What an arrow, or whatever else a version of Arrow Rain does, deals of {@code base} flat damage for a hero with
     * {@code stats}.
     */
    public static double damage(StatsComponent stats, double base) {
        return stats.abilityDamage(base * stats.power(Stat.ARROW_RAIN_POWER));
    }

    /**
     * {@link #damage} as a hit of {@code caster}.
     */
    public static Hit hit(Entity caster, double base) {
        return Combat.abilityHit(caster,
            caster.getComponent(StatsComponent.class).map(s -> base * s.power(Stat.ARROW_RAIN_POWER)).orElse(base));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", damage(stats, DAMAGE),
            "arrows", (double) arrows(stats),
            "radius", (double) RADIUS);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        var at = inRange(caster, target);
        float ground = caster.getComponent(AimComponent.class).map(aim -> aim.ground).orElse(Level.FLOOR_H);
        rain(world, caster, new Vector3(at.x, at.y, ground), RADIUS,
            caster.getComponent(StatsComponent.class).map(ArrowRainAbility::arrows).orElse(ARROWS));
    }

    /**
     * {@code target}, or out of {@link #RANGE} the point at its edge toward it.
     */
    static Vector2 inRange(Entity caster, Vector2 target) {
        var at = new Vector2(target);
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var from = new Vector2(t.pos.x, t.pos.y);
            at.sub(from).limit(RANGE).add(from);
        });
        return at;
    }

    /**
     * {@code caster} drops {@code arrows} arrows of {@link #DAMAGE} within {@code radius} tiles of {@code at}, on
     * the ground. Call
     * outside {@link World} iteration.
     */
    public static void rain(World world, Entity caster, Vector3 at, float radius, int arrows) {
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, at.z))
            .addComponent(ArrowRainComponent.class, new ArrowRainComponent(caster, arrows, INTERVAL,
                Combat.stat(caster, Stat.KNOCKBACK), hit(caster, DAMAGE)))
            .addComponent(AreaComponent.class, new AreaComponent(radius, AreaLook.DANGER))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.AREA, null));
    }
}
