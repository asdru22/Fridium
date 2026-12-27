package io.github.asdru22.fridium.systems.combat;

import io.github.asdru22.fridium.combat.Combat;
import io.github.asdru22.fridium.combat.Credit;
import io.github.asdru22.fridium.combat.Hit;
import io.github.asdru22.fridium.combat.HitResolver;
import io.github.asdru22.fridium.components.combat.BurningComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.control.PlayerComponent;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.GameSystem;
import io.github.asdru22.fridium.ecs.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server side: hurts everyone with a {@link BurningComponent} every {@link BurningComponent#PERIOD} seconds
 * ({@link HitResolver#wear}: no hit, so nothing that answers hits does), and puts the fire out after its last tick or
 * once they are dead. Add it after the systems that set fires and before
 * {@link DeathSystem}, so a death is noticed on the tick it happens.
 */
public final class BurnSystem implements GameSystem {
    private final HitResolver hits;
    /**
     * Who is hurt this tick, dealt with after iterating: to find the caster looks through the world.
     */
    private final List<Entity> due = new ArrayList<>();

    public BurnSystem(HitResolver hits) {
        this.hits = hits;
    }

    @Override
    public void update(World world, float delta) {
        world.eachEntity(BurningComponent.class, (e, fire) -> {
            fire.next -= delta;
            if (fire.next <= 0 || !Combat.alive(e)) due.add(e);
        });
        for (var e : due) e.getComponent(BurningComponent.class).ifPresent(fire -> burn(world, e, fire));
        due.clear();
    }

    private void burn(World world, Entity e, BurningComponent fire) {
        if (Combat.alive(e)) {
            fire.next += BurningComponent.PERIOD;
            var tick = fire.take();
            hits.wear(body(world, tick.caster()), e, new Hit(tick.damage(), false, tick.kind()));
        }
        if (!fire.over() && Combat.alive(e)) return;
        e.removeComponent(BurningComponent.class);
        e.getComponent(EffectsComponent.class).ifPresent(effects -> e.getComponent(StatsComponent.class)
            .ifPresent(stats -> effects.end(stats, Effects.BURNING)));
    }

    /**
     * The body the hero {@code caster} has now: a new one if it left the room and came back while the fire waited, so
     * what a kill gives reaches it. {@code caster} itself for one that has none.
     */
    private static Entity body(World world, Entity caster) {
        if (world.contains(caster)) return caster;
        return world.find(PlayerComponent.class, StatsComponent.class,
            (hero, player, stats) -> Credit.sameHero(hero, caster)).orElse(caster);
    }
}
