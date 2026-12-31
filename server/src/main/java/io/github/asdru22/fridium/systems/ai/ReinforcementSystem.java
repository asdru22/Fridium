package io.github.asdru22.fridium.systems.ai;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import io.github.asdru22.fridium.ai.AttackChance;
import io.github.asdru22.fridium.ai.NavGrid;
import io.github.asdru22.fridium.ai.NavGrids;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.TimeStop;
import io.github.asdru22.fridium.components.ai.CalledComponent;
import io.github.asdru22.fridium.components.ai.CommittedComponent;
import io.github.asdru22.fridium.components.ai.ReinforcementsComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.GrownComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.components.inventory.LootComponent;
import io.github.asdru22.fridium.components.physics.Movers;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.components.progression.XpDropComponent;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.content.progression.MobGrowth;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.entities.EnemySpawner;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Server side: runs {@link ReinforcementsComponent}s. A mob in a fight, with fewer called ones alive than it may have,
 * stands still and calls; then as many as are missing appear around it, on floor they walk from to it and away from
 * heroes. They give no XP, coins or items, so calling is never worth waiting for, and come from no marker, so they keep
 * no door shut and are gone after a reload, when the mob calls again. Once it dies, or is gone, so do they.
 * Add it after the other attacks a mob announces, which go first, and before
 * {@link io.github.asdru22.fridium.systems.combat.DeathSystem}.
 */
public final class ReinforcementSystem implements GameSystem {
    /**
     * Tiles around the caller they appear within, and tiles from each hero they keep while there is such a tile.
     */
    private static final int AROUND = 4;
    private static final float FROM_HEROES = 3;

    private final Level level;
    private final NavGrids grids;
    private final SplittableRandom rng;
    /**
     * Who calls this tick, dealt with after iterating: they spawn mobs.
     */
    private final List<Entity> calling = new ArrayList<>();
    private final Array<Vector2> path = new Array<>();

    public ReinforcementSystem(Level level, NavGrids grids, SplittableRandom rng) {
        this.level = level;
        this.grids = grids;
        this.rng = rng;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(CalledComponent.class, HealthComponent.class, (mob, called, health) -> {
            if (Combat.alive(mob) && !(world.contains(called.by()) && Combat.alive(called.by())))
                health.hurt(health.current());
        });
        world.eachEntity(ReinforcementsComponent.class, TransformComponent.class,
            (mob, call, t) -> advance(world, mob, call, t.pos, delta));
        for (var mob : calling) arrive(world, mob);
        calling.clear();
    }

    private void advance(World world, Entity mob, ReinforcementsComponent call, Vector3 pos, float delta) {
        float passed = TimeStop.delta(mob, delta);
        if (passed == 0 || !Combat.alive(mob)) return;
        if (call.callLeft <= 0) {
            call.cooldown = Math.max(0, call.cooldown - passed);
            if (call.cooldown > 0 || !AttackChance.free(level, mob, pos) || missing(world, mob, call) <= 0) return;
            call.callLeft = call.call.warning();
            mob.addComponent(CommittedComponent.class, new CommittedComponent());
            mob.getComponent(EffectsComponent.class).ifPresent(effects -> mob.getComponent(StatsComponent.class)
                .ifPresent(stats -> effects.apply(stats, call.call.calling(), call.call.warning())));
        } else {
            call.callLeft -= passed;
            if (call.callLeft <= 0) {
                call.callLeft = 0;
                call.cooldown = Combat.cooldown(mob, call.call.cooldown());
                mob.removeComponent(CommittedComponent.class);
                calling.add(mob);
            }
        }
        mob.getComponent(VelocityComponent.class).ifPresent(v -> {
            v.v.x = 0;
            v.v.y = 0;
        });
    }

    /**
     * How many more may live beside {@code mob} now.
     */
    private static int missing(World world, Entity mob, ReinforcementsComponent call) {
        int[] living = {0};
        world.eachEntity(CalledComponent.class, (other, called) -> {
            if (called.by() == mob && Combat.alive(other)) living[0]++;
        });
        return call.call.most(heroes(world).size()) - living[0];
    }

    private static List<Vector3> heroes(World world) {
        var heroes = new ArrayList<Vector3>();
        world.eachEntity(PlayerComponent.class, TransformComponent.class, (hero, player, t) -> {
            if (Combat.alive(hero)) heroes.add(t.pos);
        });
        return heroes;
    }

    private void arrive(World world, Entity mob) {
        var call = mob.getComponent(ReinforcementsComponent.class).orElseThrow();
        var grown = mob.getComponent(GrownComponent.class).orElse(new GrownComponent(MobGrowth.NONE, false));
        var pos = mob.getComponent(TransformComponent.class).orElseThrow().pos;
        var places = places(world, grids.of(call.call.who().hitbox()), pos, Movers.climb(mob));
        for (int left = missing(world, mob, call); left > 0; left--) {
            // More than one on a tile only where there is nowhere else: they push each other apart.
            var at = places.size() > 1 ? places.remove(rng.nextInt(places.size())) : places.getFirst();
            var called = EnemySpawner.spawn(world, call.call.who(), at.x, at.y, grown.growth(),
                grown.abilities());
            called.getComponent(TransformComponent.class).ifPresent(t -> t.pos.z = at.z);
            called.removeComponent(LootComponent.class)
                .removeComponent(XpDropComponent.class)
                .addComponent(CalledComponent.class, new CalledComponent(mob));
        }
    }

    /**
     * Where they may appear around {@code from}: tiles within {@link #AROUND} where they fit, by {@code nav}, with a way
     * to it and back, so not on top of a tree, away from heroes if there are any such; the very spot of the caller if
     * there is none.
     */
    private List<Vector3> places(World world, NavGrid nav, Vector3 from, float climb) {
        var heroes = heroes(world);
        int homeF = NavGrid.tile(from.x), homeG = NavGrid.tile(from.y);
        var any = new ArrayList<Vector3>();
        for (int f = homeF - AROUND; f <= homeF + AROUND; f++)
            for (int g = homeG - AROUND; g <= homeG + AROUND; g++) {
                float away = Vector2.dst(f, g, from.x, from.y);
                var at = new Vector3(f, g, nav.height(f, g));
                if (away < 1 || away > AROUND || Float.isNaN(at.z)) continue;
                if (nav.findPath(at, from, climb, path) && nav.findPath(from, at, climb, path)) any.add(at);
            }
        if (any.isEmpty()) return new ArrayList<>(List.of(new Vector3(from)));
        var far = new ArrayList<>(any.stream().filter(at -> heroes.stream()
            .allMatch(hero -> Vector2.dst(at.x, at.y, hero.x, hero.y) >= FROM_HEROES)).toList());
        return far.isEmpty() ? any : far;
    }
}
