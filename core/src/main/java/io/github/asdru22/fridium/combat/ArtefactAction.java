package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Strength;

import java.util.Map;

/**
 * What an active artefact does when its wearer uses it: one class per behaviour in {@code combat/artefacts/}, held by
 * the artefact's {@link io.github.asdru22.fridium.content.items.ItemDef.Activation}, so a new behaviour is a new class
 * and not a branch in {@link io.github.asdru22.fridium.systems.ability.ArtefactSystem}. Server side, but for
 * {@link #args}, the numbers its artefact's description names.
 */
public interface ArtefactAction {
    /**
     * The numbers its artefact's description names, as they apply to a wearer with {@code stats}; none unless it
     * overrides this.
     *
     * @param strength what the level of the wearer's weapon makes of its damage and that of the artefact of its heals
     */
    default Map<String, Double> args(StatsComponent stats, Strength strength) {
        return Map.of();
    }

    /**
     * Acts once. Called outside {@link World} iteration, so it may spawn entities. The cooldown is the caller's.
     */
    void use(Use use);

    /**
     * One use of an artefact.
     *
     * @param world    the world its wearer stands in
     * @param hits     lands its hits
     * @param targets  the living entities with a team this tick, refreshed
     * @param user     the hero wearing it: attacker of its hits
     * @param id       the artefact's {@link Cooldowns} id
     * @param aim      the floor point aimed at, on the f and g axes
     * @param strength what the level of the user's weapon makes of its damage and that of the artefact of its heals
     */
    record Use(World world, HitResolver hits, Targeting targets, Entity user, String id, Vector2 aim,
               Strength strength) {
    }
}
