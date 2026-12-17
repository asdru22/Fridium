package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.Level;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.ArrowRainComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.NetKind;
import io.github.asdru22.fridium.stats.Stat;

import java.util.Map;

/**
 * Rains {@link #ARROWS} arrows from the sky onto random spots within {@link #RADIUS} tiles of the cursor (at most {@link #RANGE} tiles from the caster), marked by a
 * red circle on the floor until the last one lands. Each arrow deals {@link #DAMAGE} flat damage, scaled by the caster's
 * {@link Stat#ABILITY_DAMAGE}, and never crits.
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
     * Flat damage of each arrow, before {@link Stat#ABILITY_DAMAGE}.
     */
    public static final double DAMAGE = 10;
    /**
     * Seconds between arrows.
     */
    private static final float INTERVAL = 0.06f;
    private static final double COST = 25;

    @Override
    public String id() {
        return "arrow_rain";
    }

    @Override
    public String name() {
        return "Arrow Rain";
    }

    @Override
    public double manaCost() {
        return COST;
    }

    /**
     * Arrows one cast drops for a caster with {@code stats}: {@link #ARROWS} plus its {@link Stat#ARROW_RAIN_ARROWS}.
     */
    public static int arrows(StatsComponent stats) {
        return ARROWS + (int) Math.round(stats.value(Stat.ARROW_RAIN_ARROWS));
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        return Map.of("damage", stats.abilityDamage(DAMAGE),
            "arrows", (double) arrows(stats),
            "radius", (double) RADIUS);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        float knockback = Combat.stat(caster, Stat.KNOCKBACK);
        var at = new Vector2(target);
        // Out of range: cast at the edge of the range, toward the cursor.
        caster.getComponent(TransformComponent.class).ifPresent(t -> {
            var from = new Vector2(t.pos.x, t.pos.y);
            at.sub(from).limit(RANGE).add(from);
        });
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, Level.FLOOR_H))
            .addComponent(ArrowRainComponent.class, new ArrowRainComponent(caster, caster.getComponent(StatsComponent.class).map(ArrowRainAbility::arrows).orElse(ARROWS), INTERVAL, knockback, Combat.abilityHit(caster, DAMAGE)))
            .addComponent(AreaComponent.class, new AreaComponent(RADIUS, AreaLook.DANGER))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.AREA, null));
    }
}
