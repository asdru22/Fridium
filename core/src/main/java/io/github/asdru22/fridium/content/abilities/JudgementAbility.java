package io.github.asdru22.fridium.content.abilities;

import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.ability.JudgementComponent;
import io.github.asdru22.fridium.components.combat.EffectsComponent;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.components.physics.TransformComponent;
import io.github.asdru22.fridium.content.DescriptionArgs;
import io.github.asdru22.fridium.content.effects.Effects;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.net.Protocol.CastResult.Outcome;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Marks the foe nearest the cursor with {@link Effects#MARKED} for {@link #SECONDS}, one foe at a time: marking another
 * ends the mark on the first. The foe must be within {@link #AIM_RADIUS} tiles of the cursor and {@link #RANGE} of the
 * caster, else the cast is refused. Hidden foes cannot be marked.
 */
public final class JudgementAbility implements Ability {
    /**
     * Seconds the mark lasts.
     */
    public static final float SECONDS = 6;
    /**
     * Farthest the marked foe can be from the cursor, in tiles.
     */
    public static final float AIM_RADIUS = 2;
    /**
     * Farthest the marked foe can be from the caster, in tiles.
     */
    public static final float RANGE = 8;
    private static final double COST = 25;

    @Override
    public String id() {
        return "judgement";
    }

    @Override
    public double manaCost(StatsComponent stats) {
        return COST;
    }

    @Override
    public Map<String, Double> args(StatsComponent stats) {
        var args = new HashMap<>(DescriptionArgs.of(Effects.MARKED.stats()).args(stats));
        args.put("seconds", (double) SECONDS);
        args.put("radius", (double) AIM_RADIUS);
        args.put("range", (double) RANGE);
        return args;
    }

    @Override
    public Optional<Outcome> refuse(World world, Entity caster, Vector2 target) {
        return foe(world, caster, target).isPresent() ? Optional.empty() : Optional.of(Outcome.NO_TARGET);
    }

    @Override
    public void cast(World world, Entity caster, Vector2 target) {
        foe(world, caster, target).ifPresent(foe -> {
            caster.getComponent(JudgementComponent.class).map(j -> j.marked).filter(old -> old != foe)
                .ifPresent(JudgementAbility::unmark);
            foe.getComponent(StatsComponent.class).ifPresent(stats -> foe.getComponent(EffectsComponent.class)
                .ifPresent(fx -> {
                    fx.apply(stats, Effects.MARKED, SECONDS);
                    caster.getOrAdd(JudgementComponent.class, () -> new JudgementComponent(foe)).marked = foe;
                }));
        });
    }

    private static void unmark(Entity foe) {
        foe.getComponent(StatsComponent.class).ifPresent(stats -> foe.getComponent(EffectsComponent.class)
            .ifPresent(fx -> fx.end(stats, Effects.MARKED)));
    }

    /**
     * The foe a cast at {@code target} would mark, if any.
     */
    private static Optional<Entity> foe(World world, Entity caster, Vector2 target) {
        var at = caster.getComponent(TransformComponent.class);
        if (at.isEmpty()) return Optional.empty();
        var from = at.get().pos;
        var targets = new Targeting();
        targets.refresh(world);
        var near = new ArrayList<Entity>();
        targets.eachHostile(caster, new Vector3(target.x, target.y, from.z), AIM_RADIUS, foe -> {
            var pos = foe.getComponent(TransformComponent.class).orElseThrow().pos;
            if (Vector2.dst(from.x, from.y, pos.x, pos.y) <= RANGE && foe.hasComponent(EffectsComponent.class))
                near.add(foe);
        });
        return near.stream().min(Comparator.comparingDouble(foe -> {
            var pos = foe.getComponent(TransformComponent.class).orElseThrow().pos;
            return Vector2.dst2(target.x, target.y, pos.x, pos.y);
        }));
    }
}
