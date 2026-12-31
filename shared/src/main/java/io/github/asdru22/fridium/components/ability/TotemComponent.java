package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.abilities.TotemUpgrade;
import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;
import io.github.asdru22.fridium.physics.ReachShape;
import io.github.asdru22.fridium.stats.Strength;

import java.util.List;

/**
 * Server side: makes the entity a totem of {@code def} planted by {@code owner}, whose stats scale what it does.
 * {@link io.github.asdru22.fridium.systems.ability.TotemSystem} runs its action every period and wears its health down
 * over its {@link #lifetime}.
 */
public final class TotemComponent implements Component {
    public final TotemDef def;
    /**
     * Who planted it. Stays set if the owner dies: the totem stands until its health is gone. It goes with an
     * owner who leaves.
     */
    public final Entity owner;
    /**
     * What planted it, by its {@link io.github.asdru22.fridium.combat.Cooldowns} id: an ability or an artefact. An owner
     * has a limited number standing from each.
     */
    public final String source;
    /**
     * Seconds it stands if nothing hits it: how long its full health takes to wear down. The def's unless its spawner
     * says otherwise.
     */
    public float lifetime;
    /**
     * How far it reaches around its middle. The def's unless its spawner says otherwise.
     */
    public ReachShape reach;
    /**
     * How strong what it does is: 1 as defined, 1.2 for 20% more. Its action makes of it what fits.
     */
    public float power = 1;
    /**
     * What the levels of its owner's items made of its damage and heals when it was planted.
     */
    public Strength strength = Strength.NONE;
    /**
     * What its owner's skills add to it, as they were when it was planted, so they hold even if the owner dies.
     */
    public List<TotemUpgrade> upgrades = List.of();
    /**
     * Seconds until its next action. A double, like health, so that an action due as the totem wears out is not lost to
     * rounding.
     */
    public double timer;

    public TotemComponent(TotemDef def, Entity owner, String source) {
        this.def = def;
        this.owner = owner;
        this.source = source;
        this.lifetime = def.lifetime();
        this.reach = def.reach();
        this.timer = def.period();
    }
}
