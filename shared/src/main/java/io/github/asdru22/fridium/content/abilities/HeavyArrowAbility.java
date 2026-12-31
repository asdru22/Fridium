package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.HitArea;
import io.github.asdru22.fridium.combat.spawn.ProjectileSpawner;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.AimComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.AreaLook;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.projectiles.Projectiles;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.ReachShape.Sphere;
import io.github.asdru22.fridium.stats.Stat;

import java.util.HashMap;
import java.util.Map;

/**
 * The Deadeye's Arrow Rain: one huge arrow that lands under the cursor after {@link #SECONDS}, hurts the foes within
 * {@link #RADIUS} tiles for {@link #DAMAGE}, grown as {@link ArrowRainAbility#damage}, and stands there as a
 * {@link Totems#HEAVY_ARROW}. {@link io.github.asdru22.fridium.systems.ability.HeavyArrowSystem} lands it. As many small
 * arrows as {@link Stat#ARROW_RAIN_ARROWS} adds fall around it as it does.
 */
public final class HeavyArrowAbility implements Ability {
    /**
     * Tiles around the middle in which it hurts foes, and small arrows fall.
     */
    public static final float RADIUS = 1;
    /**
     * Seconds until it lands, for foes to walk away.
     */
    public static final float SECONDS = 0.8f;
    public static final double DAMAGE = 60;
    /**
     * Tiles over the ground it falls from, and its size next to that of any arrow.
     */
    private static final float HEIGHT = 14, SCALE = 3;

    @Override
    public String id() {
        return "heavy_arrow";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return ArrowRainAbility.COST;
    }

    /**
     * What it deals, and the numbers of the totem it becomes.
     */
    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(Totems.HEAVY_ARROW.args(stats, TotemBoost.of(stats)));
        args.put("damage", ArrowRainAbility.damage(stats, DAMAGE));
        args.put("around", (double) RADIUS);
        return args;
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        var at = ArrowRainAbility.inRange(caster, target);
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(at.x, at.y, Level.FLOOR_H))
            .addComponent(HeavyArrowComponent.class, new HeavyArrowComponent(caster,
                ArrowRainAbility.hit(caster, DAMAGE), HitArea.blow(new Sphere(RADIUS)), Combat.stat(caster, Stat.KNOCKBACK), SECONDS))
            .addComponent(AreaComponent.class, new AreaComponent(RADIUS, AreaLook.DANGER))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.AREA, null));
        fall(world, caster, at);
    }

    /**
     * The arrow as players see it fall, straight down: only a look, as what it does happens all at once.
     */
    private static void fall(World world, Entity caster, Vector2 at) {
        float ground = caster.getComponent(AimComponent.class).map(aim -> aim.ground).orElse(Level.FLOOR_H);
        ProjectileSpawner.spawn(world, Projectiles.ARROW.scaled(SCALE).falling(0), caster,
                new Vector3(at.x, at.y, ground + HEIGHT), new Vector3(0, 0, -HEIGHT / SECONDS), new Vector2(0, -1), 0, null)
            .getComponent(ProjectileComponent.class).ifPresent(arrow -> {
                arrow.harmless = true;
                arrow.stays = 0;
            });
    }
}
