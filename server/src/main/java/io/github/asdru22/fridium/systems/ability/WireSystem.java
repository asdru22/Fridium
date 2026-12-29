package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Pace;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.combat.HealthComponent;
import io.github.asdru22.fridium.components.combat.ProjectileComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.components.physics.VelocityComponent;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.abilities.WireUpgrade;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: strings the wire of each {@link TripwireComponent} whose shots have all stopped, as its {@link WireShape}
 * runs and in place of the last one its hero had, and runs every {@link WireComponent}: it hurts whom it
 * {@linkplain WireTouch touches}, each foe again and again for as long as it stays there, and is gone when its time is
 * up or its owner is dead or away. Whatever more it does is up to its {@link WireUpgrade}s. Its invulnerability frames
 * count for the wire alone, so they shield no foe from its owner's arrows. Add it after
 * {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}, which stops the shots.
 */
public final class WireSystem implements GameSystem {
    private final Level level;
    private final HitResolver hits;
    /**
     * Heroes whose wire is strung this tick, once iteration ends.
     */
    private final List<Entity> ready = new ArrayList<>();
    /**
     * This tick's wires, run after iterating, as upgrades may spawn.
     */
    private final List<Entity> wires = new ArrayList<>();

    public WireSystem(Level level, HitResolver hits) {
        this.level = level;
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(TripwireComponent.class, (hero, tripwire) -> {
            if (tripwire.allLanded()) ready.add(hero);
        });
        for (var hero : ready) {
            string(world, hero, hero.getComponent(TripwireComponent.class).orElseThrow().ends);
            hero.removeComponent(TripwireComponent.class);
        }
        ready.clear();
        world.eachEntity(WireComponent.class, (e, wire) -> wires.add(e));
        for (var e : wires) run(world, e, e.getComponent(WireComponent.class).orElseThrow(), delta);
        wires.clear();
    }

    /**
     * Strings a wire of {@code hero} between {@code ends}; none, and its last one stays, if there is no room for it.
     */
    private void string(World world, Entity hero, Vector3[] ends) {
        var stats = hero.getComponent(StatsComponent.class).orElseGet(StatsComponent::new);
        var shape = WireShape.of(level, ends, TripwireAbility.length(stats)).orElse(null);
        if (shape == null) return;
        world.eachEntity(WireComponent.class, (e, last) -> {
            if (Credit.sameHero(last.owner, hero)) last.replaced = true;
        });
        var wire = new WireComponent(hero, TripwireAbility.hit(hero, TripwireAbility.DAMAGE), shape.corners(),
            shape.closed(), TripwireAbility.seconds(stats), WireUpgrade.of(hero));
        world.spawn()
            .addComponent(TransformComponent.class,
                new TransformComponent(wire.middle.x, wire.middle.y, wire.middle.z))
            .addComponent(WireComponent.class, wire)
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.WIRE, null));
    }

    private void run(World world, Entity e, WireComponent wire, float delta) {
        if (wire.replaced || !world.contains(wire.owner) || !Combat.alive(wire.owner)) {
            world.despawn(e);
            return;
        }
        // First of all, as a death in its last moment may still keep it up.
        for (var it = wire.caught.iterator(); it.hasNext(); ) {
            var foe = it.next();
            if (Combat.alive(foe)) continue;
            it.remove();
            for (var upgrade : wire.upgrades) upgrade.died(wire, foe);
        }
        if (wire.left <= 0) {
            for (var upgrade : wire.upgrades) upgrade.ended(world, hits, wire);
            world.despawn(e);
            return;
        }
        for (var upgrade : wire.upgrades) upgrade.tick(world, level, wire, delta);
        if (!wire.upgrades.isEmpty()) cross(world, wire, delta);
        wire.left -= delta;
        wire.waits.pass(delta);
        wire.caught.clear();
        world.eachEntity(HealthComponent.class, TransformComponent.class, (foe, health, t) -> {
            if (!hits.canFollowUp(wire.owner, foe) || !WireTouch.touches(wire.corners, wire.closed, t.pos)) return;
            wire.caught.add(foe);
            if (wire.waits.over(foe) && hits.canHit(wire.owner, e, foe)) hurt(e, wire, foe);
        });
    }

    /**
     * Tells the upgrades of {@code wire} which projectiles fly through it, looking a tick ahead: one that meets a foe right
     * behind the wire was told of before it lands.
     */
    private static void cross(World world, WireComponent wire, float delta) {
        world.eachEntity(ProjectileComponent.class, TransformComponent.class, (e, shot, t) -> {
            var velocity = e.getComponent(VelocityComponent.class).map(v -> v.v).orElse(null);
            if (!shot.flying() || velocity == null) return;
            float passed = Pace.delta(e, delta);
            var from = new Vector3(t.pos).mulAdd(velocity, -passed);
            var to = new Vector3(t.pos).mulAdd(velocity, passed);
            if (!WireTouch.crosses(wire.corners, wire.closed, from, to)) return;
            for (var upgrade : wire.upgrades) upgrade.crossed(wire, e, shot);
        });
    }

    private void hurt(Entity e, WireComponent wire, Entity foe) {
        var hit = wire.hit;
        for (var upgrade : wire.upgrades) hit = upgrade.striking(wire, foe, hit);
        // From no side: whoever stands in it has it all around.
        if (hits.land(wire.owner, e, foe, hit, new Vector2(), 0) == Hit.Result.LANDED) wire.hurt.add(foe);
        wire.waits.start(foe, TripwireAbility.EVERY);
    }
}
