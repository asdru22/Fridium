package io.github.asdru22.fridium.combat;

import com.badlogic.gdx.math.Vector3;
import io.github.asdru22.fridium.ai.Targeting;
import io.github.asdru22.fridium.components.combat.StatsComponent;
import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.content.totems.TotemBoost;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.ecs.World;
import io.github.asdru22.fridium.stats.Strength;

import java.util.List;
import java.util.Map;

/**
 * What a totem does each time its period comes round: one class per behaviour, held by its
 * {@link io.github.asdru22.fridium.content.totems.TotemDef}, so a new behaviour is a new class and not a branch in
 * {@link io.github.asdru22.fridium.systems.ability.TotemSystem}. Server side. Hits land through
 * {@link Pulse#hits}, with the totem as attacker, so they never reach its allies.
 */
public interface TotemAction {
    /**
     * The numbers its totem's description names, for one that an owner with {@code stats} plants with {@code boost}; none
     * unless it overrides this.
     */
    default Map<String, Double> args(StatsComponent stats, TotemBoost boost) {
        return Map.of();
    }

    /**
     * Tiles a totem of {@code power} reaches, whose def says {@code radius}: an action whose power is its reach makes it
     * wider.
     */
    default float reach(float radius, float power) {
        return radius;
    }

    /**
     * Acts once. Called outside {@link World} iteration, so it may spawn entities.
     */
    void act(Pulse pulse);

    /**
     * One firing of a totem.
     *
     * @param world    the world it stands in
     * @param hits     lands its hits
     * @param targets  the living entities with a team this tick, refreshed
     * @param totem    the totem: attacker of its hits, on its owner's team
     * @param owner    who placed it; its stats scale the totem's power. May have died or left since.
     * @param at       where the totem stands
     * @param radius   tiles the totem reaches
     * @param power    how strong the totem is: 1 as defined, 1.2 for 20% more
     * @param strength what the levels of its owner's items made of its damage and heals when it was planted
     * @param upgrades what its owner's skills add to it, for the action to ask
     */
    record Pulse(World world, HitResolver hits, Targeting targets, Entity totem, Entity owner, Vector3 at,
                 float radius, float power, Strength strength, List<TotemUpgrade> upgrades) {
    }
}
