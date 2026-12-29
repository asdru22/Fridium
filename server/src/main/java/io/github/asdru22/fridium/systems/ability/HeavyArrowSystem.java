package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.spawn.TotemSpawner;
import io.github.asdru22.fridium.components.ability.AreaComponent;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Collision;
import io.github.asdru22.fridium.physics.Reach;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: lands each {@link HeavyArrowComponent} once its time is up: hurts the foes in its circle, tells its
 * shooter's {@link RainUpgrade}s, as any rain does, drops the small arrows around it and plants the totem it becomes, in
 * place of the last one. Its shooter may have died by then. Add it before {@link ArrowRainSystem}.
 */
public final class HeavyArrowSystem implements GameSystem {
    /**
     * Tiles above or below the ground it lands on that it reaches.
     */
    private static final float HEIGHT = 1.5f;
    /**
     * Tiles between the places looked at for one where it can stand.
     */
    private static final float STEP = 0.1f;

    private final Level level;
    private final HitResolver hits;
    private final List<Entity> landing = new ArrayList<>();

    public HeavyArrowSystem(Level level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HeavyArrowComponent.class, (e, arrow) -> {
            arrow.left -= delta;
            if (arrow.left <= 0) landing.add(e);
        });
        for (var e : landing) {
            var pos = e.getComponent(TransformComponent.class).orElseThrow().pos;
            land(world, e.getComponent(HeavyArrowComponent.class).orElseThrow(), ground(pos.x, pos.y),
                e.getComponent(AreaComponent.class).orElseThrow().radius());
            world.despawn(e);
        }
        landing.clear();
    }

    private void land(World world, HeavyArrowComponent arrow, Vector3 at, float radius) {
        var shooter = arrow.shooter;
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (hits.canFollowUp(shooter, foe) && Reach.within(at, t.pos, radius, HEIGHT))
                hurt(world, arrow, foe, at, t.pos);
        });
        for (var upgrade : RainUpgrade.of(shooter)) upgrade.landed(world, shooter, at, radius);
        int around = shooter.getComponent(StatsComponent.class)
            .map(stats -> (int) Math.round(stats.value(Stat.ARROW_RAIN_ARROWS))).orElse(0);
        if (around > 0) ArrowRainAbility.rain(world, shooter, new Vector2(at.x, at.y), radius, around);
        var stands = standing(at, shooter);
        if (stands != null) TotemSpawner.spawn(world, Totems.HEAVY_ARROW, shooter, Abilities.HEAVY_ARROW.id(),
            TotemBoost.of(shooter), stands.x, stands.y, stands.z);
    }

    private void hurt(World world, HeavyArrowComponent arrow, Entity foe, Vector3 at, Vector3 pos) {
        Hit hit = arrow.hit;
        for (var upgrade : RainUpgrade.of(arrow.shooter)) hit = upgrade.striking(world, arrow.shooter, foe, at, hit);
        // It lands all at once, so a hit a moment ago must not save a foe from it.
        hits.followUp(arrow.shooter, foe, hit, new Vector2(pos.x - at.x, pos.y - at.y).nor(), arrow.knockback);
    }

    /**
     * {@code at}, or the nearest place from there toward {@code shooter} where a body has room: not inside a wall, nor
     * outside the map. Null if there is none.
     */
    private Vector3 standing(Vector3 at, Entity shooter) {
        var from = shooter.getComponent(TransformComponent.class).map(t -> t.pos).orElse(at);
        int steps = Math.max(1, (int) Math.ceil(Vector2.dst(at.x, at.y, from.x, from.y) / STEP));
        for (int i = 0; i <= steps; i++) {
            float share = (float) i / steps;
            var next = ground(at.x + (from.x - at.x) * share, at.y + (from.y - at.y) * share);
            if (Collision.fits(level, next.x, next.y, next.z, 0)) return next;
        }
        return null;
    }

    private Vector3 ground(float f, float g) {
        return new Vector3(f, g, Collision.highestGround(level, f, g));
    }
}
