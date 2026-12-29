package io.github.asdru22.fridium.systems.ability;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.combat.Hits;
import io.github.asdru22.fridium.components.ability.TripwireComponent;
import io.github.asdru22.fridium.components.ability.WireComponent;
import io.github.asdru22.fridium.components.net.NetKind;
import io.github.asdru22.fridium.components.net.NetKindComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.abilities.TripwireAbility;
import io.github.asdru22.fridium.content.level.Level;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: strings the wire of each {@link TripwireComponent} whose shots have all stopped, along its
 * {@link WirePath} and in place of the last one its hero had, and runs every {@link WireComponent}: it hurts whom it
 * {@linkplain WireTouch touches}, each foe again and again for as long as it stays there, and is gone when its time is
 * up or its owner is dead or away. Its invulnerability frames count for the wire alone, so they shield no foe from its
 * owner's arrows. Add it after {@link io.github.asdru22.fridium.systems.combat.ProjectileSystem}, which stops the shots.
 */
public final class WireSystem implements GameSystem {
    /**
     * Seconds of rounding that never make a foe wait a tick longer.
     */
    private static final float EPSILON = 1e-4f;

    private final Level level;
    private final HitResolver hits;
    /**
     * Heroes whose wire is strung this tick, once iteration ends.
     */
    private final List<Entity> ready = new ArrayList<>();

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
        world.eachEntity(WireComponent.class, (e, wire) -> run(world, e, wire, delta));
    }

    /**
     * Strings a wire of {@code hero} between {@code ends}; none, and its last one stays, if there is no room for it.
     */
    private void string(World world, Entity hero, Vector3[] ends) {
        var path = WirePath.of(level, ends[0], ends[1], TripwireAbility.LENGTH).orElse(null);
        if (path == null) return;
        world.eachEntity(WireComponent.class, (e, last) -> {
            // Its time is up at once, so it does not hurt anyone in its last tick beside the new one.
            if (Credit.sameHero(last.owner, hero)) last.left = 0;
        });
        var middle = new Vector3(path.from()).lerp(path.to(), 0.5f);
        world.spawn()
            .addComponent(TransformComponent.class, new TransformComponent(middle.x, middle.y, middle.z))
            .addComponent(WireComponent.class, new WireComponent(hero, Combat.abilityHit(hero, TripwireAbility.DAMAGE),
                List.of(path.from(), path.to()), TripwireAbility.SECONDS))
            .addComponent(NetKindComponent.class, new NetKindComponent(NetKind.WIRE, null));
    }

    private void run(World world, Entity e, WireComponent wire, float delta) {
        if (wire.left <= 0 || !world.contains(wire.owner) || !Combat.alive(wire.owner)) {
            world.despawn(e);
            return;
        }
        wire.left -= delta;
        wire.waits.replaceAll((foe, wait) -> wait - delta);
        wire.waits.values().removeIf(wait -> wait <= EPSILON);
        Hits.eachTarget(world, hits, wire.owner, e, (foe, t) -> {
            if (wire.waits.containsKey(foe) || !WireTouch.touches(wire.corners, t.pos)) return;
            // From no side: whoever stands in it has it all around.
            hits.land(wire.owner, e, foe, wire.hit, new Vector2(), 0);
            wire.waits.put(foe, TripwireAbility.EVERY);
        });
    }
}
