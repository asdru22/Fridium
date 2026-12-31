package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.StruckThings;
import io.github.asdru22.fridium.combat.spawn.TotemSpawner;
import io.github.asdru22.fridium.components.ability.HeavyArrowComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.Abilities;
import io.github.asdru22.fridium.content.abilities.ArrowRainAbility;
import io.github.asdru22.fridium.content.abilities.HeavyArrowAbility;
import io.github.asdru22.fridium.content.abilities.RainUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.content.totems.Totems;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.physics.Hitbox;
import io.github.asdru22.fridium.physics.Standing;
import io.github.asdru22.fridium.stats.Stat;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: puts each {@link HeavyArrowComponent} on the floor below the point it was aimed at, lets players see it
 * fall there, and lands it once its time is up: hurts the foes in its circle and strikes its
 * shooter's own things there ({@link StruckThings}), tells its
 * shooter's {@link RainUpgrade}s, as any rain does, drops the small arrows around it and plants the totem it becomes, in
 * place of the last one. Its shooter may have died by then. Add it before {@link ArrowRainSystem}.
 */
public final class HeavyArrowSystem implements GameSystem {

    private final Level level;
    private final HitResolver hits;
    private final List<Entity> landing = new ArrayList<>();
    /**
     * Those players do not see fall yet.
     */
    private final List<Entity> starting = new ArrayList<>();
    /**
     * The hits of the arrow that lands, until each foe's is known.
     */
    private final List<Blow> blows = new ArrayList<>();

    public HeavyArrowSystem(Level level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(HeavyArrowComponent.class, TransformComponent.class, (e, arrow, t) -> {
            // The floor below the point aimed at, whatever becomes of it meanwhile.
            t.pos.set(Standing.ground(level, t.pos));
            arrow.left -= delta;
            if (arrow.left <= 0) landing.add(e);
            else if (!arrow.falls) starting.add(e);
        });
        for (var e : starting) {
            var arrow = e.getComponent(HeavyArrowComponent.class).orElseThrow();
            arrow.falls = true;
            HeavyArrowAbility.fall(world, arrow.shooter, at(e), arrow.left);
        }
        starting.clear();
        for (var e : landing) {
            land(world, e.getComponent(HeavyArrowComponent.class).orElseThrow(), at(e));
            world.despawn(e);
        }
        landing.clear();
    }

    private static Vector3 at(Entity e) {
        return e.getComponent(TransformComponent.class).orElseThrow().pos;
    }

    private void land(World world, HeavyArrowComponent arrow, Vector3 at) {
        var shooter = arrow.shooter;
        // As high as the middle of someone standing there.
        var over = Hitbox.ACTOR.middle(at);
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (hits.canFollowUp(shooter, foe) && arrow.reach.reaches(hits, at, over, foe, t.pos))
                blows.add(blow(world, arrow, foe, at, t.pos));
        });
        // It lands on all at once: what an upgrade makes of a hit, such as more for the nearest foe, must not depend on who
        // of them died of it already.
        for (var blow : blows)
            if (hits.canFollowUp(shooter, blow.foe)) hits.followUp(shooter, blow.foe, blow.hit, blow.away, arrow.knockback);
        blows.clear();
        for (var upgrade : RainUpgrade.of(shooter)) upgrade.landed(world, shooter, at, arrow.reach.shape());
        int around = shooter.getComponent(StatsComponent.class)
            .map(stats -> (int) Math.round(stats.value(Stat.ARROW_RAIN_ARROWS))).orElse(0);
        if (around > 0) ArrowRainAbility.rain(world, shooter, at, arrow.reach.width(), around);
        StruckThings.strike(world, hits, shooter, arrow.reach.struck(hits, at, over));
        var stands = Standing.nearest(level, at, shooter.getComponent(TransformComponent.class).map(t -> t.pos).orElse(at));
        if (stands != null) TotemSpawner.spawn(world, Totems.HEAVY_ARROW, shooter, Abilities.HEAVY_ARROW.id(),
            TotemBoost.of(shooter), stands.x, stands.y, stands.z);
    }

    /**
     * What {@code foe}, standing at {@code pos}, takes of {@code arrow}. A follow-up, as a hit a moment ago must not save
     * it.
     */
    private static Blow blow(World world, HeavyArrowComponent arrow, Entity foe, Vector3 at, Vector3 pos) {
        Hit hit = arrow.hit;
        for (var upgrade : RainUpgrade.of(arrow.shooter)) hit = upgrade.striking(world, arrow.shooter, foe, at, hit);
        return new Blow(foe, hit, new Vector2(pos.x - at.x, pos.y - at.y).nor());
    }

    private record Blow(Entity foe, Hit hit, Vector2 away) {
    }
}
