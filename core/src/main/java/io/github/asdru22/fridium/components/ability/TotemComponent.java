package io.github.asdru22.fridium.components.ability;

import io.github.asdru22.fridium.content.totems.TotemDef;
import io.github.asdru22.fridium.ecs.Component;
import io.github.asdru22.fridium.ecs.Entity;

/**
 * Server side: makes the entity a totem of {@code def} planted by {@code owner}, whose stats scale what it does.
 * {@link io.github.asdru22.fridium.systems.ability.TotemSystem} runs its action every period and despawns it when its
 * time is up.
 */
public final class TotemComponent implements Component {
    public final TotemDef def;
    /**
     * Who planted it. Stays set if the owner dies: the totem stands until its time is up. It goes with an
     * owner who leaves.
     */
    public final Entity owner;
    /**
     * Seconds until it crumbles.
     */
    public float lifeLeft;
    /**
     * Seconds until its next action.
     */
    public float timer;

    public TotemComponent(TotemDef def, Entity owner) {
        this.def = def;
        this.owner = owner;
        this.lifeLeft = def.lifetime();
        this.timer = def.period();
    }
}
